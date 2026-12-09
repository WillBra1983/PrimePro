using UnityEngine;

namespace PrimePro.Space3D
{
    public sealed partial class SectorFlight
    {
        const int DustCount = 28;
        const float DustRadius = 48f;
        readonly Vector3[] motes = new Vector3[DustCount];
        readonly Vector3[] moteQuads = new Vector3[DustCount * 4];
        readonly Color32[] moteColors = new Color32[DustCount * 4];
        Mesh motionMesh;
        Material motionPaint;
        Transform motionField;
        System.Random motionRandom;
        double flightDistance;

        void BuildMotionField()
        {
            flightDistance = 0;
            motionField = null;
            motionMesh = null;
            motionRandom = new System.Random(mission.StarSeed ^ 0x2F57);
            var shader = Resources.Load<Shader>("FlightDust");
            if (shader == null) return;
            if (motionPaint == null) motionPaint = new Material(shader);
            var indices = new int[DustCount * 6];
            for (int i = 0; i < DustCount; i++)
            {
                motes[i] = DustDirection() * (DustRadius * Mathf.Pow((float)motionRandom.NextDouble(), 1f / 3f));
                int v = i * 4, j = i * 6;
                indices[j] = v; indices[j + 1] = v + 2; indices[j + 2] = v + 1;
                indices[j + 3] = v + 1; indices[j + 4] = v + 2; indices[j + 5] = v + 3;
            }
            motionMesh = new Mesh { name = "Rastros de poeira", vertices = moteQuads, triangles = indices };
            motionMesh.MarkDynamic();
            motionField = MeshObject("Poeira proxima", motionMesh, motionPaint);
        }

        Vector3 DustDirection()
        {
            float y = (float)motionRandom.NextDouble() * 2f - 1f;
            float azimuth = (float)motionRandom.NextDouble() * Mathf.PI * 2f;
            float radius = Mathf.Sqrt(1f - y * y);
            return new Vector3(radius * Mathf.Cos(azimuth), y, radius * Mathf.Sin(azimuth));
        }

        void AdvanceMotionField(Vector3 displacement)
        {
            flightDistance += displacement.magnitude;
            if (motionMesh == null) return;
            for (int i = 0; i < DustCount; i++)
            {
                motes[i] -= displacement;
                if (motes[i].sqrMagnitude <= DustRadius * DustRadius) continue;
                Vector3 direction = DustDirection();
                if (Vector3.Dot(direction, displacement) < 0) direction = -direction;
                motes[i] = direction * (DustRadius - .1f);
            }
        }

        void DrawMotionField()
        {
            if (motionField == null || cockpit == null) return;
            float speed = velocity.magnitude;
            bool visible = InFlight && !progress.reduceMotion && speed > ManualCruise*.95f;
            motionField.gameObject.SetActive(visible);
            if (!visible) return;
            motionField.position = cockpit.transform.position;
            Vector3 drift = velocity * .012f;
            Vector3 right = cockpit.transform.right, up = cockpit.transform.up, forward = cockpit.transform.forward;
            for (int i = 0; i < DustCount; i++)
            {
                Vector3 p = motes[i];
                float depth = Vector3.Dot(p, forward), radius = p.magnitude;
                float fade = Mathf.Clamp01((DustRadius - radius) / 8f) * Mathf.Clamp01((depth - 2f) / 6f);
                int j = i * 4;
                Vector3 trail = Vector3.ProjectOnPlane(drift, p.normalized);
                if (trail.sqrMagnitude < .0004f) trail = up * .022f;
                Vector3 width = Vector3.Cross(trail, p).normalized;
                if (width == Vector3.zero) width = right;
                width *= Mathf.Max(.01f, depth * .0009f);
                var tint = new Color32(148, 186, 204, (byte)(fade * Mathf.Lerp(8f, 32f, Mathf.Clamp01(speed / 118f))));
                moteQuads[j] = p - width; moteQuads[j + 1] = p + width;
                moteQuads[j + 2] = p + trail - width * .30f; moteQuads[j + 3] = p + trail + width * .30f;
                moteColors[j] = moteColors[j + 1] = tint;
                tint.a = 0;
                moteColors[j + 2] = moteColors[j + 3] = tint;
            }
            motionMesh.vertices = moteQuads;
            motionMesh.colors32 = moteColors;
            motionMesh.bounds = new Bounds(Vector3.zero, Vector3.one * (DustRadius + 3f) * 2f);
        }
    }
}
