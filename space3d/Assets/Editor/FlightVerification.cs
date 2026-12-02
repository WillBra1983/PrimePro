using System;
using UnityEditor;
using UnityEngine;

namespace PrimePro.Space3D
{
    public static class FlightVerification
    {
        [MenuItem("Prime War/Verificar voo")]
        public static void Run()
        {
            Require(FlightMath.Axis(2.9f) == 0, "neutral zone");
            Require(FlightMath.Axis(-18) < 0 && FlightMath.Axis(30) == 1, "steering response");
            var combined = new Vector2(.65f, -.4f);
            var single = FlightMath.Turn(Quaternion.identity, combined, 1f);
            var subdivided = Quaternion.identity;
            for (int i = 0; i < 100; i++) subdivided = FlightMath.Turn(subdivided, combined, .01f);
            Require(Quaternion.Angle(single, subdivided) < .05f, "combined turn independent of subdivision");
            Require(Quaternion.Angle(FlightMath.Turn(single, Vector2.zero, 1f), single) < .05f,
                "neutral input preserves full 3D attitude");
            var orientation = Quaternion.identity;
            for (int i = 0; i < 180; ++i)
                orientation = FlightMath.Turn(orientation, Vector2.right, 360f / (105f * 180f));
            Require(Vector3.Angle(orientation * Vector3.forward, Vector3.forward) < 0.1f, "unbounded full turn");
            Require((FlightMath.Turn(Quaternion.identity, Vector2.up, 0.5f) * Vector3.forward).y > 0.4f, "pitch");
            var firstBank = FlightMath.BankToward(Quaternion.identity, Vector3.back, 5f);
            Require(Mathf.Abs(Vector3.Angle(Vector3.forward, firstBank * Vector3.forward) - 5f) < .01f &&
                Vector3.Angle(Vector3.up, firstBank * Vector3.up) < .01f, "a rear contact starts a turn, not a flip");
            for (int i = 0; i < 36; i++) firstBank = FlightMath.BankToward(firstBank, Vector3.back, 5f);
            Require(Vector3.Angle(Vector3.back, firstBank * Vector3.forward) < .1f, "a committed reversal reaches heading");
            Vector3 targetAfterTurn = Quaternion.Inverse(FlightMath.Turn(Quaternion.identity, Vector2.right, 180f / 105f))
                * (Vector3.forward * 200f);
            Require(FlightDynamics.TargetSide(targetAfterTurn.x, targetAfterTurn.y, targetAfterTurn.z) == RadarSide.Rear,
                "radar shows a formerly forward target behind after a half turn");
            var origin = new Vector3(4, -1, 3);
            var target = origin + Vector3.forward * 100;
            var lead = FlightMath.Aim(origin, target, Vector3.right * 60, 100);
            Require(Vector3.Distance(lead, new Vector3(0.6f, 0, 0.8f)) < 0.001f, "moving intercept");
            Require(FlightMath.TryIntercept(origin, target, Vector3.right * 60, 100, out var direction, out var seconds)
                && Vector3.Distance(origin + direction * (100 * seconds), target + Vector3.right * (60 * seconds)) < 0.01f,
                "reticle and projectile intercept coincide");
            Require(!FlightMath.TryIntercept(origin, target, Vector3.forward * 102, 100, out _, out _), "no lock on unreachable target");
            Require(FlightMath.Aim(origin, target, Vector3.forward * 102, 100) == Vector3.forward,
                "unreachable fallback");
            var cover = GameObject.CreatePrimitive(PrimitiveType.Sphere);
            try
            {
                cover.layer = 8;
                cover.transform.position = origin + lead * 40;
                Physics.SyncTransforms();
                Require(Physics.Linecast(origin, origin + lead * 100, 1 << 8), "blocked flight path");
                Require(!Physics.Linecast(origin, target, 1 << 8), "lead path distinct from target line");
            }
            finally { UnityEngine.Object.DestroyImmediate(cover); }
            Debug.Log("Space flight verification passed.");
        }

        static void Require(bool passed, string check)
        {
            if (!passed) throw new InvalidOperationException(check);
        }
    }
}
