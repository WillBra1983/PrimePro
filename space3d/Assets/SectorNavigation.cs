using System.Collections.Generic;
using UnityEngine;

namespace PrimePro.Space3D
{
    public sealed partial class SectorFlight
    {
        bool orbitActive, orbitCaptured;
        Opponent pursuitTarget;
        Vector3 orbitNormal, orbitPreviousRadial;
        float orbitRadius, orbitDirection, orbitTurn, orbitAltitude;
        int orbitLaps;
        float planetRadius;

        sealed class Obstacle
        {
            public Transform Body;
            public Vector3 Velocity;
            public float Radius;
            public int Integrity;
        }

        readonly Dictionary<Collider, Obstacle> obstacles = new Dictionary<Collider, Obstacle>(40);
        readonly List<Obstacle> drifters = new List<Obstacle>(8);

        void ResetNavigation()
        {
            orbitActive = orbitCaptured = false;
            pursuitTarget = null;
            orbitPreviousRadial = Vector3.zero;
            orbitTurn = orbitAltitude = 0f;
            orbitLaps = 0;
            obstacles.Clear();
            drifters.Clear();
        }

        void ToggleOrbit()
        {
            if(AtmosphericFlight){ToggleRoutePilot();return;}
            routePilot=false;approachBody=false;
            if (!InFlight || planetBody == null) return;
            if (orbitActive) { ReleaseOrbit(); return; }
            Vector3 radial = (pilot.position - planetBody.position).normalized;
            if (radial.sqrMagnitude < 0.1f) return;
            if (pursuitTarget != null) ReleasePursuit();
            orbitNormal = Vector3.ProjectOnPlane(pilot.up, radial).normalized;
            if (orbitNormal.sqrMagnitude < 0.1f)
                orbitNormal = Vector3.ProjectOnPlane(pilot.right, radial).normalized;
            Vector3 tangent = Vector3.Cross(orbitNormal, radial).normalized;
            float facing = Vector3.Dot(pilot.forward, tangent);
            orbitDirection = Mathf.Abs(facing) > 0.08f
                ? Mathf.Sign(facing) : Mathf.Sign(Vector3.Dot(pilot.right, tangent));
            orbitRadius = planetRadius + (planetRadius > 260f ? 185f : 105f);
            orbitCaptured = false;
            orbitPreviousRadial = Vector3.zero;
            orbitTurn = 0;
            orbitLaps = 0;
            orbitActive = true;
            steer = Vector2.zero;
            calibrated = false;
            Notify("Aproximação orbital");
        }

        void ReleaseOrbit()
        {
            if (!orbitActive) return;
            orbitActive = orbitCaptured = false;
            if (!inertia) throttle = Mathf.Clamp01(velocity.magnitude / ManualCruise);
            Notify("Pilotagem manual");
        }

        void TogglePursuit()
        {
            if (!InFlight) return;
            routePilot=false;approachBody=false;
            if (pursuitTarget != null) { ReleasePursuit(); return; }
            TrackRadar();
            if (radarTarget == null || radarTarget.health <= 0)
            {
                Notify("Nenhum alvo no radar");
                return;
            }
            if (orbitActive) ReleaseOrbit();
            pursuitTarget = radarTarget;
            steer = Vector2.zero;
            calibrated = false;
            Notify("Perseguição ativa");
        }

        void ReleasePursuit(bool destroyed = false)
        {
            if (pursuitTarget == null) return;
            pursuitTarget = null;
            if (!inertia) throttle = Mathf.Clamp01(velocity.magnitude / ManualCruise);
            if (!destroyed) Notify("Pilotagem manual");
        }

        Vector3 GuidePursuit(float dt)
        {
            var contact = pursuitTarget;
            Vector3 toContact = contact.body.position - pilot.position;
            float lead = FlightDynamics.PursuitLookAhead(toContact.magnitude);
            float trail = FlightDynamics.TrailDistance(contact.radius, contact.boss);
            Vector3 follow = contact.body.position + contact.velocity * lead - contact.body.forward * trail;
            Vector3 offset = follow - pilot.position;
            Vector3 desired = Vector3.ClampMagnitude(offset.normalized * FlightDynamics.PursuitClosingSpeed(offset.magnitude)
                + contact.velocity, 129f);

            // Do not cut directly through a contact when crossing from its nose to its tail.
            Vector3 course = desired.normalized;
            if (course.sqrMagnitude > 0.1f && Physics.SphereCast(pilot.position, 2.3f, course, out var obstacle,
                Mathf.Clamp(velocity.magnitude * 0.78f, 18f, 72f), ObstacleMask | EnemyMask, QueryTriggerInteraction.Ignore))
            {
                var sidestep = Vector3.ProjectOnPlane(desired, obstacle.normal);
                if (sidestep.sqrMagnitude < 500f)
                    sidestep += Vector3.ProjectOnPlane(contact.body.right, obstacle.normal) * 47f;
                desired = Vector3.ClampMagnitude(sidestep + obstacle.normal * 29f, 88f);
            }

            // Follow the course, rather than rotating on the spot to stare at the target.
            if (desired.sqrMagnitude > .1f)
            {
                Vector3 forward=desired.normalized;
                if(Vector3.Angle(forward,toContact)<35)forward=Vector3.Lerp(forward,toContact.normalized,.35f).normalized;
                pilot.rotation=Quaternion.RotateTowards(pilot.rotation,Quaternion.LookRotation(forward,Vector3.up),75f*dt);
            }
            return desired;
        }

        Vector3 GuideOrbit(float dt)
        {
            Vector3 offset = pilot.position - planetBody.position;
            orbitAltitude = Mathf.Max(0, offset.magnitude - planetRadius);
            float height = Vector3.Dot(offset, orbitNormal);
            Vector3 flat = offset - orbitNormal * height;
            float distance = flat.magnitude;
            Vector3 radial = distance > 0.01f ? flat / distance : orbitPreviousRadial.normalized;
            if (radial.sqrMagnitude < 0.1f) radial = Vector3.ProjectOnPlane(pilot.forward, orbitNormal).normalized;
            Vector3 tangent = Vector3.Cross(orbitNormal, radial) * orbitDirection;
            float lateral = FlightDynamics.OrbitTangentSpeed(orbitRadius, distance, height);
            float vertical = Mathf.Clamp(-height * 0.58f, -43f, 43f);
            Vector3 desired = Vector3.ClampMagnitude(tangent * lateral + orbitNormal * vertical +
                radial * FlightDynamics.OrbitRadialSpeed(orbitRadius, distance), 76f);
            Vector3 forward = desired.normalized;
            if (forward.sqrMagnitude > 0.1f && Physics.SphereCast(pilot.position, 3.2f, forward, out var obstacle,
                Mathf.Clamp(velocity.magnitude * 0.66f, 14f, 48f), ObstacleMask, QueryTriggerInteraction.Ignore))
            {
                Vector3 around = Vector3.ProjectOnPlane(desired, obstacle.normal);
                if (around.sqrMagnitude < 300f) around += Vector3.ProjectOnPlane(tangent, obstacle.normal) * 29f;
                desired = Vector3.ClampMagnitude(around + obstacle.normal * 24f, 66f);
            }
            if (FlightDynamics.OrbitCaptured(orbitRadius, distance, height, Vector3.Dot(velocity, orbitNormal)))
            {
                if (!orbitCaptured) Notify("Órbita estabilizada");
                if (orbitPreviousRadial.sqrMagnitude > 0.1f)
                {
                    orbitTurn = Mathf.Max(0, orbitTurn + Vector3.SignedAngle(orbitPreviousRadial, radial, orbitNormal) * orbitDirection);
                    if (orbitTurn >= 360f)
                    {
                        orbitTurn -= 360f;
                        orbitLaps++;
                        Notify(orbitLaps == 1 ? "Volta orbital completa" : $"Voltas orbitais: {orbitLaps}");
                        PlayCue(pickupCue);
                    }
                }
                orbitCaptured = true;
                orbitPreviousRadial = radial;
            }
            else
            {
                orbitCaptured = false;
                orbitPreviousRadial = Vector3.zero;
            }

            // Side thrust flies the orbit while the cabin faces partly inward.
            Vector3 nose = Vector3.Lerp(desired.normalized, (tangent * 0.58f - radial).normalized,
                Mathf.Clamp01((lateral - 7f) / 55f));
            if (nose.sqrMagnitude > 0.02f)
                pilot.rotation = Quaternion.RotateTowards(pilot.rotation, Quaternion.LookRotation(nose, orbitNormal), dt * 55f);
            return desired;
        }

        void RegisterObstacle(GameObject body, float diameter, bool debris, Vector3 velocity)
        {
            var collider = body.GetComponent<Collider>();
            if (collider == null) return;
            var obstacle = new Obstacle { Body = body.transform, Velocity = velocity,
                Radius = diameter * 0.48f, Integrity = FlightDynamics.ObstacleIntegrity(diameter, debris) };
            obstacles.Add(collider, obstacle);
            if (velocity.sqrMagnitude > 0f) drifters.Add(obstacle);
        }

        void BuildDrifters()
        {
            int count = 2 + stage / 16;
            for (int i = 0; i < count; ++i)
            {
                bool debris = i % 3 == 2;
                float size = 4.8f + (i % 3) * 1.8f;
                float x = (i % 2 == 0 ? -1 : 1) * (24f + i * 9f);
                var point = FreePoint(new Vector3(x, (i % 3 - 1) * 8f, 225 + i * 58f), size);
                var obj = Shape(debris ? PrimitiveType.Cube : PrimitiveType.Sphere, sector, point - sector.position,
                    debris ? new Vector3(size, size * 0.25f, size * 0.65f)
                           : new Vector3(size, size * 0.81f, size * 0.92f), debris ? alloy : dust, 8);
                obj.name = debris ? "Destroço em deriva" : "Asteroide em deriva";
                if (!debris) SculptRock(obj, i % stones.Length);
                RegisterObstacle(obj, size, debris, new Vector3(-x * 0.07f, (i % 2 == 0 ? 0.6f : -0.8f), -13f - 1.6f * i));
            }
        }

        void MoveDrifters(float dt)
        {
            foreach (var body in drifters)
            {
                if (MoveBody(body.Body, body.Velocity * dt, body.Radius, ObstacleMask | PilotMask, out var impact))
                {
                    if (impact.collider.gameObject.layer == 10) DamagePilot(18);
                    body.Velocity = Vector3.Reflect(body.Velocity, impact.normal) * 0.84f;
                }
                body.Body.Rotate(17f * dt, 27f * dt, 13f * dt, Space.Self);
            }
        }

        bool DamageObstacle(Collider collider, Vector3 contact, int damage)
        {
            if (!obstacles.TryGetValue(collider, out var obstacle)) return false;
            obstacle.Integrity -= damage;
            if (obstacle.Integrity > 0)
            {
                Debris(contact, 0.55f, 3);
                return true;
            }
            score=SpaceCampaign.ScoreAfter(score,8);destroyedHazards++;
            obstacles.Remove(collider);
            drifters.Remove(obstacle);
            Vector3 center = obstacle.Body.position;
            obstacle.Body.gameObject.SetActive(false);
            Destroy(obstacle.Body.gameObject);
            Burst(center, Mathf.Max(1.2f, obstacle.Radius * 0.69f));
            return true;
        }
    }
}
