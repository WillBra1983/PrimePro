using System;

namespace PrimePro.Space3D
{
    public enum RadarSide { Front, Rear, Left, Right, Above, Below }

    public sealed class FlightWeapons
    {
        public bool Auto { get; private set; }
        public float Heat { get; private set; }
        public bool Cooling { get; private set; }
        float cooldown;

        public void ToggleAuto() => Auto = !Auto;

        public void Reset()
        {
            Heat = cooldown = 0;
            Cooling = false;
        }

        public bool Advance(float seconds, bool manual, int upgrade)
        {
            cooldown = Math.Max(0, cooldown - seconds);
            Heat = Math.Max(0, Heat - 28f * seconds);
            if (Cooling && Heat <= 56f) Cooling = false;
            if ((!Auto && !manual) || cooldown > 0f || Cooling) return false;
            cooldown += Math.Max(0.085f, 0.20f - upgrade * 0.01f);
            Heat = Math.Min(100f, Heat + 5f);
            Cooling = Heat >= 100f;
            return true;
        }
    }

    public static class FlightDynamics
    {
        public static float HeadingError(float right, float up, float forward)
        {
            return (float)(Math.Atan2(Math.Sqrt((double)right * right + (double)up * up), forward) * 180d / Math.PI);
        }

        public static float BearingRotation(float right, float up)
            => Math.Abs(right) + Math.Abs(up) < 0.001f ? 90f : (float)(Math.Atan2(right, up) * 180d / Math.PI);

        public static float TrailDistance(float radius, bool commander) => (commander ? 54f : 34f) + Math.Max(0f, radius);
        public static float PursuitLookAhead(float distance) => Math.Max(0.16f, Math.Min(1.65f, distance / 175f));
        public static float PursuitClosingSpeed(float distance) => Math.Max(0f, Math.Min(93f, distance * 1.14f));

        public static bool ShouldBreakPass(float now, float reengageAt, float distance, bool commander, bool departing)
            => !departing && now >= reengageAt && distance < (commander ? 74f : 45f);

        public static bool OrbitCaptured(float orbitRadius, float planarRadius, float height, float verticalSpeed = 0)
            => Math.Abs(orbitRadius - planarRadius) <= 35f && Math.Abs(height) <= 28f && Math.Abs(verticalSpeed) <= 12f;

        public static float OrbitRadialSpeed(float orbitRadius, float planarRadius)
            => Math.Max(-72f, Math.Min(49f, (orbitRadius - planarRadius) * 0.46f));

        public static float OrbitTangentSpeed(float orbitRadius, float planarRadius, float height)
        {
            float error = Math.Abs(orbitRadius - planarRadius) + Math.Abs(height) * 0.6f;
            return 68f - Math.Min(1f, Math.Max(0f, (error - 32f) / 170f)) * 63f;
        }

        public static int ObstacleIntegrity(float diameter, bool debris)
            => debris ? 12 : Math.Max(12, Math.Min(60, (int)Math.Ceiling(diameter * 2.9f)));

        public static float SurveyTime(float current, float seconds, float distanceSquared, float speedSquared)
        {
            return distanceSquared <= 25f * 25f && speedSquared <= 52f * 52f
                ? Math.Min(0.72f, current + seconds) : Math.Max(0, current - seconds * 2f);
        }

        public static bool SpendPulse(ref float energy, float remainingCooldown)
        {
            if (energy < 36f || remainingCooldown > 0) return false;
            energy -= 36f;
            return true;
        }

        public static RadarSide TargetSide(float right, float up, float forward)
        {
            float horizontal = Math.Abs(right) + Math.Abs(forward);
            if (horizontal <= Math.Abs(up) * 0.25f && Math.Abs(up) > 0.01f)
                return up > 0 ? RadarSide.Above : RadarSide.Below;
            if (Math.Abs(forward) <= Math.Abs(right) * 0.14f)
                return right < 0 ? RadarSide.Left : RadarSide.Right;
            return forward > 0 ? RadarSide.Front : RadarSide.Rear;
        }

        public static bool ValidGravity(float magnitudeSquared)
            => !float.IsNaN(magnitudeSquared) && !float.IsInfinity(magnitudeSquared) && magnitudeSquared >= .25f;

        public static float Axis(float angle)
        {
            float t = Math.Max(0, Math.Min(1, (Math.Abs(angle) - 3f) / 27f));
            return Math.Sign(angle) * (float)Math.Pow(t, 1.35);
        }

        public static bool TryTravelTime(double a, double b, double c, out float time)
        {
            time = 0;
            if (c < 0.0000001) return false;
            double root;
            if (Math.Abs(a) < 0.000001) root = b < -0.000001 ? -c / b : -1;
            else
            {
                double discriminant = b * b - 4d * a * c;
                if (discriminant < 0d) return false;
                double sqrt = Math.Sqrt(discriminant);
                double q = -0.5d * (b + (b < 0d ? -sqrt : sqrt));
                if (q == 0d) return false;
                double t0 = q / a, t1 = c / q;
                root = t0 > 0 && t1 > 0 ? Math.Min(t0, t1) : Math.Max(t0, t1);
            }
            if (!(root > 0) || root > float.MaxValue) return false;
            time = (float)root;
            return time > 0;
        }
    }
}
