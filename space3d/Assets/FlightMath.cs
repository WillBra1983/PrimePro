using UnityEngine;

namespace PrimePro.Space3D
{
    public static class FlightMath
    {
        public static float Axis(float angle) => FlightDynamics.Axis(angle);

        public static Quaternion Turn(Quaternion orientation, Vector2 input, float seconds)
        {
            // Integrate a local angular velocity in one rotation: combined turns do not
            // depend on how the simulation interval is subdivided.
            Vector3 rate = new Vector3(-input.y * 70f, input.x * 105f, 0f);
            float speed = rate.magnitude;
            return speed < .0001f ? orientation :
                (orientation * Quaternion.AngleAxis(speed * seconds, rate / speed)).normalized;
        }

        public static Quaternion BankToward(Quaternion orientation, Vector3 direction, float degrees)
        {
            Vector3 forward = orientation * Vector3.forward;
            if (direction.sqrMagnitude < .0001f) return orientation;
            direction.Normalize();
            float alignment = Vector3.Dot(forward, direction);
            if (alignment > .999999f) return orientation;
            Vector3 axis = Vector3.Cross(forward, direction);
            if (axis.sqrMagnitude < .000001f) axis = orientation * Vector3.up;
            float turn = Mathf.Min(degrees, Mathf.Acos(Mathf.Clamp(alignment, -1f, 1f)) * Mathf.Rad2Deg);
            return Quaternion.AngleAxis(turn, axis.normalized) * orientation;
        }

        public static Vector3 Aim(Vector3 origin, Vector3 target, Vector3 velocity, float speed)
        {
            return TryIntercept(origin, target, velocity, speed, out var direction, out _) ?
                direction : (target - origin).normalized;
        }

        public static bool TryIntercept(Vector3 origin, Vector3 target, Vector3 velocity, float speed,
            out Vector3 direction, out float time)
        {
            var offset = target - origin;
            if (!FlightDynamics.TryTravelTime(velocity.sqrMagnitude - (double)speed * speed,
                2d * Vector3.Dot(offset, velocity), offset.sqrMagnitude, out time))
            {
                direction = offset.normalized;
                return false;
            }
            direction = (offset + velocity * time).normalized;
            return direction.sqrMagnitude > 0.01f;
        }
    }
}
