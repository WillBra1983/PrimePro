using UnityEngine;

namespace PrimePro.Space3D
{
    public sealed partial class SectorFlight
    {
        Material stellarPaint;

        // A single mesh keeps bright stars sharp when the panorama is magnified.
        // This decorative layer is seeded, not an astronomical catalogue.
        void BuildStellarPoints(Transform sky, System.Random random)
        {
            var shader = Resources.Load<Shader>("StellarPoint");
            if (shader == null) return;
            if (stellarPaint == null) stellarPaint = new Material(shader);
            const int count = 720;
            var vertices = new Vector3[count * 4];
            var colors = new Color[count * 4];
            var uv = new Vector2[count * 4];
            var indices = new int[count * 6];
            for (int i = 0; i < count; i++)
            {
                float y = (float)random.NextDouble() * 2 - 1;
                float a = (float)random.NextDouble() * Mathf.PI * 2;
                float r = Mathf.Sqrt(1 - y * y);
                var n = new Vector3(r * Mathf.Cos(a), y, r * Mathf.Sin(a));
                var right = Vector3.Cross(n, Mathf.Abs(y) > .98f ? Vector3.right : Vector3.up).normalized;
                var up = Vector3.Cross(right, n);
                float brightness = Mathf.Pow((float)random.NextDouble(), 4);
                float size = Mathf.Lerp(3.2f, 13.8f, brightness);
                var center = n * 12000;
                var tint = Color.Lerp(new Color(.65f, .79f, 1), new Color(1, .86f, .67f),
                    (float)random.NextDouble()) * Mathf.Lerp(.35f, 1, brightness);
                tint.a = 1;
                int v = i * 4, t = i * 6;
                vertices[v] = center - right * size - up * size;
                vertices[v + 1] = center + right * size - up * size;
                vertices[v + 2] = center - right * size + up * size;
                vertices[v + 3] = center + right * size + up * size;
                uv[v] = Vector2.zero; uv[v + 1] = Vector2.right;
                uv[v + 2] = Vector2.up; uv[v + 3] = Vector2.one;
                for (int j = 0; j < 4; j++) colors[v + j] = tint;
                indices[t] = v; indices[t + 1] = v + 2; indices[t + 2] = v + 1;
                indices[t + 3] = v + 1; indices[t + 4] = v + 2; indices[t + 5] = v + 3;
            }
            var mesh = new Mesh { name = "Estrelas pontuais", vertices = vertices,
                uv = uv, colors = colors, triangles = indices };
            mesh.RecalculateBounds();
            var points = MeshObject("Estrelas brilhantes", mesh, stellarPaint);
            // Preserve world size: the panorama sphere itself has a large scale.
            points.SetParent(sky, true);
        }
    }
}
