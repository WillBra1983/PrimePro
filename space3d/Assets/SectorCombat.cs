using System.Collections.Generic;
using UnityEngine;

namespace PrimePro.Space3D
{
    public sealed partial class SectorFlight
    {
        sealed class Opponent
        {
            public Collider[] secondaryHitboxes;
            public Transform body, muzzle;
            public Vector3 velocity, departure, evasion;
            public int health, maximum, slot;
            public bool boss, escort;
            public float cooldown, radius, departUntil, evadeUntil, reengageAt;
            public PatrolRole role;
        }

        sealed class Bolt
        {
            public Transform body;
            public Vector3 velocity;
            public bool player, identification;
            public int damage;
            public float ttl, radius;
        }

        enum Cargo { Prime, Repair, Weapon, Part, Life }
        struct Pickup
        {
            public Transform body;
            public Cargo type;
            public int value;
        }

        readonly List<Opponent> opponents = new List<Opponent>(8);
        readonly Dictionary<Collider, Opponent> targets = new Dictionary<Collider, Opponent>(8);
        readonly List<Pickup> pickups = new List<Pickup>(16);
        readonly List<Bolt> bolts = new List<Bolt>(72);
        readonly Stack<Transform> boltPool = new Stack<Transform>(48);
        Opponent boss, lockedTarget, radarTarget;
        Vector3 aimDirection, manualAim;
        float aimDistance, feedbackUntil, muzzleFlashUntil, pulseCooldown, dangerAt;
        string feedback;
        bool bossDeployed;
        int defeated, bossWave, reinforcementCount;
        bool pulseShot;

        void ResetCombat()
        {
            opponents.Clear();
            targets.Clear();
            pickups.Clear();
            bolts.Clear();
            boltPool.Clear();
            boss = lockedTarget = radarTarget = null;
            bossDeployed = false;
            defeated = bossWave = reinforcementCount = 0;
            feedbackUntil = muzzleFlashUntil = pulseCooldown = dangerAt = 0;
            pulseShot = false;
            cannon.Reset();
            feedback = "";
            aimDirection = Vector3.forward;
            manualAim = Vector3.forward;
            aimDistance = 170f;
        }

        void PopulateCombat()
        {
            for (int i = 0; i < mission.InitialPatrols; i++)
                SpawnOpponent(new Vector3((i % 2 == 0 ? -1 : 1) * (14 + 12 * (i / 2)), (i % 3 - 1) * 12, 340 + i * 70), i);

            int[] prizes = {3, 7, 11, 23, 31, 43, 61, 73, 101, 137, 211, 317, 503, 727, 1009};
            for (int i = 0; i < 3; i++)
                AddPickup(new Vector3((i - 1) * 14f, i == 1 ? 11f : -4f, 82f + 44f * i), Cargo.Prime,
                    prizes[(stage * 7 + i * 3) % prizes.Length]);
        }

        bool Shielded(Opponent enemy)
        {
            if (enemy == null || !enemy.boss) return false;
            foreach (var escort in opponents)
                if (escort.escort && escort.health > 0) return true;
            return false;
        }

        void DeployBoss()
        {
            bossDeployed = true;
            Vector3 center = pilot.position + pilot.forward * 250f;
            boss = SpawnOpponent(FreePoint(center, 18f), 0, true);
            int count = SpaceCampaign.Escorts(stage);
            for (int i = 0; i < count; i++)
                SpawnOpponent(FreePoint(boss.body.position - pilot.forward * 30 + pilot.right * ((i + .5f - count * .5f) * 28), 8),
                    i + 1, false, true);
            Notify("Comandante " + SpaceCampaign.Label(stage));
            PlayCue(alertCue);
        }

        Vector3 FreePoint(Vector3 center, float radius)
        {
            for (int i = 0; i < 10; i++)
            {
                if (!Physics.CheckSphere(center, radius, ObstacleMask | EnemyMask | PilotMask)) return center;
                center += pilot.up * radius * 2.5f;
            }
            return center;
        }

        void TickCombat(float dt)
        {
            if (!InFlight) return;
            TickPickups();
            UpdateSurvey(dt);
            if (!bossDeployed && opponents.Count == 0 && journeyLeg >= (reinforcementCount<mission.Reinforcements?reinforcementCount+2:5))
            {
                if (reinforcementCount < mission.Reinforcements) DeployReinforcements();
                else DeployBoss();
            }
            TrackTarget();
            TrackPrimeAim();
            TrackRadar();
            pulseCooldown = Mathf.Max(0, pulseCooldown - dt);
            if (pulseShot)
            {
                if (FlightDynamics.SpendPulse(ref energy, pulseCooldown))
                {
                    LaunchBolt(muzzle.position, aimDirection, true, 39 + weapons * 4, true, true);
                    pulseCooldown = 1.15f;
                    muzzleFlashUntil = elapsed + 0.12f;
                    PlayCue(alertCue);
                }
                else Notify(energy < 36f ? "Energia insuficiente" : "Pulso recarregando");
                pulseShot = false;
            }
            bool wasCooling = cannon.Cooling;
            if (cannon.Advance(dt, manualShot || manualHeld || Input.GetKey(KeyCode.Space), weapons))
            {
                LaunchBolt(muzzle.position, aimDirection, true, 12 + weapons * 2 + Mathf.Min(6, rescues),false,manualShot||manualHeld||Input.GetKey(KeyCode.Space));
                muzzleFlashUntil = elapsed + 0.08f;
                PlayCue(shotCue);
            }
            if (!wasCooling && cannon.Cooling) Notify("Armas superaquecidas");
            manualShot = false;
            for (int i = 0; i < opponents.Count; i++) FlyOpponent(opponents[i], dt);
            Physics.SyncTransforms();
            DetectDanger();
            TickBolts(dt);
        }

        void DeployReinforcements()
        {
            int wave = ++reinforcementCount;
            Vector3 center = pilot.position + pilot.forward * 220;
            for (int i = 0; i < 2 + (stage >= 38 ? 1 : 0); i++)
                SpawnOpponent(FreePoint(center + pilot.right * ((i - 1) * 32) + pilot.up * (i * 13), 10f), i + wave);
            Notify($"Reforços {wave}/{mission.Reinforcements}");
            PlayCue(alertCue);
        }

        void DetectDanger()
        {
            if (dangerAt > elapsed) return;
            foreach (var bolt in bolts)
            {
                if (bolt.player) continue;
                Vector3 approach = bolt.velocity - velocity, delta = pilot.position - bolt.body.position;
                float until = Vector3.Dot(delta, approach) / Mathf.Max(approach.sqrMagnitude, 0.01f);
                if (until < 0.18f || until > 0.70f || (delta - approach * until).sqrMagnitude > 7f * 7f) continue;
                dangerAt = elapsed + 0.61f;
                break;
            }
        }

        void TrackRadar()
        {
            if (pursuitTarget != null) { radarTarget = pursuitTarget; return; }
            if (lockedTarget != null) { radarTarget = lockedTarget; return; }
            float limit = radarTarget != null
                ? (radarTarget.body.position - pilot.position).sqrMagnitude * 0.82f
                : float.PositiveInfinity;
            foreach (var target in opponents)
            {
                float distance = (target.body.position - pilot.position).sqrMagnitude;
                if (target == radarTarget || distance >= limit) continue;
                radarTarget = target;
                limit = distance;
            }
        }

        void TrackTarget()
        {
            Opponent previous = lockedTarget;
            lockedTarget = null;
            aimDirection = autoAim ? pilot.forward : pilot.TransformDirection(manualAim);
            aimDistance = 170f;
            if (!autoAim) return;
            float best = float.PositiveInfinity;
            foreach (var target in opponents)
            {
                if (Shielded(target)) continue;
                Vector3 delta = target.body.position - muzzle.position;
                float distance = delta.magnitude;
                float angle = Vector3.Angle(pilot.forward, delta);
                if (distance > 650f * mission.Visibility || angle > (target == previous ? 20f : 14f)) continue;
                Vector3 view = cockpit.WorldToViewportPoint(target.body.position);
                if (view.z <= 0 || view.x < 0 || view.x > 1 || view.y < 0 || view.y > 1) continue;
                float rank = angle + distance * 0.012f - (target == previous ? 4f : 0f) - (target == pursuitTarget ? 8f : 0f);
                if (rank >= best || Physics.Linecast(muzzle.position, target.body.position, ObstacleMask)) continue;
                if (!FlightMath.TryIntercept(muzzle.position, target.body.position, target.velocity, BoltSpeed,
                    out Vector3 lead, out float time) || Vector3.Angle(pilot.forward, lead) > 23f || time > 2.1f) continue;
                float travel = time * BoltSpeed;
                if (Physics.Linecast(muzzle.position, muzzle.position + lead * travel, ObstacleMask)) continue;
                best = rank;
                lockedTarget = target;
                aimDirection = lead;
                aimDistance = travel;
            }
        }

        void AimManualAt(Vector2 point)
        {
            if (autoAim) return;
            var ray = cockpit.ScreenPointToRay(point);
            var relative = pilot.InverseTransformDirection(ray.direction);
            manualAim = Vector3.RotateTowards(Vector3.forward, relative, 16f * Mathf.Deg2Rad, 0f);
        }

        void FlyOpponent(Opponent enemy, float dt)
        {
            var body = enemy.body;
            Vector3 toPilot = pilot.position - body.position;
            float distance = toPilot.magnitude;
            Vector3 toward = distance > .01f ? toPilot / distance : body.forward;
            float sideSign = enemy.slot % 2 == 0 ? 1f : -1f;
            Vector3 side = Vector3.Cross(Vector3.up, toward);
            side = (side.sqrMagnitude > .02f ? side.normalized : body.right) * sideSign;
            bool retreat = elapsed < enemy.departUntil;
            if (FlightDynamics.ShouldBreakPass(elapsed, enemy.reengageAt, distance, enemy.boss, retreat))
            {
                retreat = true;
                enemy.departUntil = elapsed + (enemy.boss ? 3.1f : 2.5f);
                enemy.reengageAt = enemy.departUntil + 1.4f;
                enemy.departure = (body.forward * .60f + side * .92f - toward * .52f).normalized;
            }
            // A convoy keeps travelling. It slows for a distant player, never teleports back.
            bool travelling=enemy.boss||(!enemy.escort&&enemy.slot%2==0);
            float flank = distance > 180f ? (enemy.role == PatrolRole.Interceptor ? .36f : .22f) : .12f;
            Vector3 lead = (toPilot + velocity * Mathf.Clamp(distance / 340f, .08f, .85f)).normalized;
            Vector3 goal = retreat ? enemy.departure : lead + side * flank;
            if (!retreat && enemy.escort && boss != null && distance > 145f)
            {
                Vector3 station = boss.body.position + toward * 32f + side * (22 + enemy.slot * 6f);
                goal = Vector3.Lerp(goal, (station - body.position).normalized, .38f);
            }
            if(travelling)goal=JourneyEnemyDirection(enemy);
            if (elapsed >= enemy.evadeUntil)
            {
                Vector3 dodge = IncomingThreat(enemy);
                if (dodge.sqrMagnitude > .001f)
                {
                    enemy.evasion = dodge;
                    enemy.evadeUntil = elapsed + .48f;
                }
            }
            if (elapsed < enemy.evadeUntil)
                goal += enemy.evasion * (enemy.boss ? .45f : .85f) * Mathf.Min(1f, (enemy.evadeUntil - elapsed) * 6f);
            if (Physics.SphereCast(body.position, enemy.radius * 0.7f, goal.normalized, out var obstacle,
                enemy.radius + 21f, ObstacleMask, QueryTriggerInteraction.Ignore))
            {
                goal = Vector3.ProjectOnPlane(goal, obstacle.normal) + obstacle.normal * 0.7f;
                if (Vector3.Cross(goal, obstacle.normal).sqrMagnitude < 0.01f)
                    goal += (side.sqrMagnitude > 0.05f ? side : Vector3.right);
            }
            if (goal.sqrMagnitude > 0.01f)
                body.rotation = FlightMath.BankToward(body.rotation, goal, (enemy.boss ? 43f : 69f) * dt);
            float pace = enemy.boss ? 32f + stage * 0.35f :
                (42f + stage * 0.57f + (enemy.role == PatrolRole.Interceptor ? 9f : 0f)) * mission.ScoutPace;
            if(travelling)pace=Mathf.Min(72,pace+22)*Mathf.Lerp(1,.35f,Mathf.InverseLerp(450,1100,distance));
            enemy.velocity = Vector3.MoveTowards(enemy.velocity, body.forward * (pace + (retreat && !travelling ? 7f : 0f)), (53f + stage * 0.4f) * dt);
            if (MoveBody(body, enemy.velocity * dt, enemy.radius, ObstacleMask | PilotMask, out var hit))
                enemy.velocity = Vector3.Reflect(enemy.velocity, hit.normal) * 0.27f;
            enemy.cooldown -= dt;
            if (enemy.cooldown > 0 || distance > (enemy.boss ? 385f : 305f) ||
                Physics.Linecast(enemy.muzzle.position, pilot.position, ObstacleMask)) return;
            Vector3 aim = FlightMath.Aim(enemy.muzzle.position, pilot.position, velocity, EnemyBoltSpeed);
            float firingAngle=Vector3.Angle(body.forward,aim);
            bool rearFire=travelling&&firingAngle>145&&distance<300;
            if (firingAngle > (enemy.boss ? 36f : 27f)&&!rearFire) return;
            Vector3 emitter=rearFire?body.position-body.forward*(enemy.radius+1):enemy.muzzle.position;
            LaunchBolt(emitter, aim, false);
            if (enemy.boss && ++bossWave % (mission.CommanderPattern == 0 ? 3 : 2) == 0)
            {
                Vector3 fan = (mission.CommanderPattern == 1 ? body.up : body.right) *
                    (mission.CommanderPattern == 2 ? 0.19f : 0.12f);
                LaunchBolt(enemy.muzzle.position, (aim + fan).normalized, false);
                LaunchBolt(enemy.muzzle.position, (aim - fan).normalized, false);
            }
            enemy.cooldown = (enemy.boss ? 0.93f : 1.35f) - stage * (enemy.boss ? 0.010f : 0.013f) + enemy.slot * 0.04f;
        }

        Vector3 IncomingThreat(Opponent enemy)
        {
            float soonest = 0.48f;
            Vector3 escape = Vector3.zero;
            foreach (var bolt in bolts)
            {
                if (!bolt.player) continue;
                Vector3 relative = bolt.velocity - enemy.velocity, gap = enemy.body.position - bolt.body.position;
                float time = Vector3.Dot(gap, relative) / Mathf.Max(relative.sqrMagnitude, 0.01f);
                if (time < 0f || time >= soonest) continue;
                Vector3 miss = gap - relative * time;
                if (miss.sqrMagnitude > (enemy.radius + 3f) * (enemy.radius + 3f)) continue;
                escape = miss.sqrMagnitude > 0.16f ? miss.normalized : enemy.body.right;
                soonest = time;
            }
            return escape;
        }

        void LaunchBolt(Vector3 origin, Vector3 direction, bool player, int damage = 11, bool pulse = false, bool identify = false)
        {
            if (bolts.Count >= 96 || direction.sqrMagnitude < 0.001f) return;
            var node = boltPool.Count > 0 ? boltPool.Pop() :
                Shape(PrimitiveType.Cube, sector, origin, new Vector3(0.16f, 0.16f, 3.6f), cyan).transform;
            node.GetComponent<Renderer>().sharedMaterial = pulse ? engineHot : player ? cyan : orange;
            node.localScale = pulse ? new Vector3(0.52f, 0.52f, 5.6f) : new Vector3(0.16f, 0.16f, 3.6f);
            node.SetPositionAndRotation(origin, Quaternion.LookRotation(direction));
            node.gameObject.SetActive(true);
            bolts.Add(new Bolt { body = node, player = player, identification = identify, damage = damage, radius = pulse ? 0.31f : 0.15f,
                velocity = direction * (player ? BoltSpeed : EnemyBoltSpeed), ttl = 3f });
        }

        void TickBolts(float dt)
        {
            for (int i = bolts.Count - 1; i >= 0; i--)
            {
                var bolt = bolts[i];
                Vector3 step = bolt.velocity * dt;
                int mask = ObstacleMask | (bolt.player ? EnemyMask|PrimeSignalMask : PilotMask);
                bool hit = MoveBody(bolt.body, step, bolt.radius, mask, out var impact);
                bolt.ttl -= dt;
                if (!hit && bolt.ttl > 0) continue;
                bolt.body.gameObject.SetActive(false);
                boltPool.Push(bolt.body);
                bolts.RemoveAt(i);
                if (!hit) continue;
                if(bolt.player&&HitPrimeSignal(impact.collider,bolt.identification))continue;
                if (targets.TryGetValue(impact.collider, out var enemy)) HitOpponent(enemy, bolt.damage);
                else if (impact.collider.gameObject.layer == 10) DamagePilot(bolt.damage);
                else if (bolt.player) DamageObstacle(impact.collider, impact.point, bolt.damage);
                if (!InFlight) break;
            }
        }

        void HitOpponent(Opponent enemy, int damage)
        {
            if (Shielded(enemy)) { PlayCue(shieldCue); return; }
            int previous = enemy.health;
            enemy.health -= damage;
            if (enemy.boss)
            {
                if (previous > enemy.maximum * 2 / 3 && enemy.health <= enemy.maximum * 2 / 3)
                    AddPickup(enemy.body.position + pilot.right * 13, Cargo.Repair, 30);
                if (previous > enemy.maximum / 3 && enemy.health <= enemy.maximum / 3)
                    AddPickup(enemy.body.position - pilot.right * 13, Cargo.Life, 1);
            }
            if (enemy.health > 0) { PlayCue(hitCue); return; }
            score = SpaceCampaign.ScoreAfter(score, 22 + stage * 2);
            var position = enemy.body.position;
            targets.Remove(enemy.body.GetComponent<Collider>());
            if (enemy.secondaryHitboxes != null)
                foreach (Collider hitbox in enemy.secondaryHitboxes) targets.Remove(hitbox);
            opponents.Remove(enemy);
            enemy.body.gameObject.SetActive(false);
            Destroy(enemy.body.gameObject);
            if (lockedTarget == enemy) lockedTarget = null;
            if (radarTarget == enemy) radarTarget = null;
            if (pursuitTarget == enemy) ReleasePursuit(true);
            Burst(position, enemy.boss ? 13f : 4f);
            if (enemy.boss) { CompleteJourneyCombat(); return; }
            defeated++;
            shield=Mathf.Min(60,shield+12);
            switch (defeated % 5)
            {
                case 0: AddPickup(position, Cargo.Repair, 28); break;
                case 1: AddPickup(position, Cargo.Weapon, 1); break;
                case 2: AddPickup(position, Cargo.Part, 1); break;
                case 3: AddPickup(position, Cargo.Prime, 47); break;
                default: AddPickup(position, Cargo.Life, 1); break;
            }
        }

        void AddPickup(Vector3 position, Cargo cargo, int value)
        {
            if (cargo == Cargo.Prime && !SpaceCampaign.IsPrime(value)) return;
            var pickup = Anchor(cargo == Cargo.Prime ? value.ToString() : cargo.ToString(), sector, position - sector.position);
            Material signal = cargo == Cargo.Prime ? cyan : cargo == Cargo.Weapon ? orange : green;
            Shape(PrimitiveType.Sphere, pickup, Vector3.zero, Vector3.one * 1.6f, signal);
            Shape(PrimitiveType.Cylinder, pickup, Vector3.up * 0.82f, new Vector3(2.2f, 0.11f, 2.2f), alloy);
            Shape(PrimitiveType.Cylinder, pickup, Vector3.down * 0.82f, new Vector3(2.2f, 0.11f, 2.2f), alloy);
            pickups.Add(new Pickup { body = pickup, type = cargo, value = value });
        }

        void TickPickups()
        {
            for (int i = pickups.Count - 1; i >= 0; i--)
            {
                var pickup = pickups[i];
                pickup.body.Rotate(23f * Time.fixedDeltaTime, 71f * Time.fixedDeltaTime, 0, Space.Self);
                if ((pickup.body.position - pilot.position).sqrMagnitude > 9f * 9f) continue;
                if (pickup.type == Cargo.Prime)
                {
                    score = SpaceCampaign.ScoreAfter(score, pickup.value);
                    rescues++;
                    shield = Mathf.Min(100, shield + 35);
                    Notify($"Primo {pickup.value}  /  Escudo +35");
                }
                else if (pickup.type == Cargo.Repair)
                {
                    hull = Mathf.Min(MaxHull, hull + pickup.value);
                    Notify("Casco reparado");
                }
                else if (pickup.type == Cargo.Part)
                {
                    hullParts = Mathf.Min(8, hullParts + pickup.value);
                    hull = Mathf.Min(MaxHull, hull + 5);
                    Notify("Peça de casco");
                }
                else if (pickup.type == Cargo.Life)
                {
                    reserves = Mathf.Min(5, reserves + pickup.value);
                    Notify("Vida reserva");
                }
                else
                {
                    weapons = Mathf.Min(10, weapons + pickup.value);
                    Notify("Armamento aprimorado");
                }
                Destroy(pickup.body.gameObject);
                pickups.RemoveAt(i);
                PlayCue(pickupCue);
            }
        }

        void Notify(string text)
        {
            feedback = text;
            feedbackUntil = elapsed + 2.4f;
        }
    }
}
