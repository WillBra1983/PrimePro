using System.Collections.Generic;
using UnityEngine;

namespace PrimePro.Space3D
{
    public sealed partial class SectorFlight
    {
        Material graphite, alloy, brass, instrument, indicator, engineHot, ringsPaint;
        Transform planetBody, moonBody, powerRail;
        AudioSource driveAudio;
        float impactKinetic, shieldFlashUntil;
        readonly Mesh[] stones = new Mesh[4];
        readonly List<Spark> sparks = new List<Spark>(96);

        struct Spark
        {
            public Transform Body;
            public Vector3 Velocity;
            public float Born, Lifetime, Size;
        }

        void SetupArt()
        {
            graphite = Paint(0.11f, 0.16f, 0.21f, 0.28f);
            alloy = Paint(0.41f, 0.49f, 0.55f, 0.22f);
            brass = Paint(0.61f, 0.43f, 0.23f, 0.28f);
            instrument = Paint(0.045f, 0.10f, 0.15f, 0.45f);
            indicator = Paint(0.52f, 0.88f, 0.97f, 1f);
            engineHot = Paint(1f, 0.76f, 0.39f, 1f);
            ringsPaint = Paint(0.62f, 0.51f, 0.38f, 0.26f);
            alloy.SetFloat("_Metal", 0.72f);
            graphite.SetFloat("_Metal", 0.35f);
            brass.SetFloat("_Metal", 0.45f);
            graphite.SetFloat("_Paneling", 0.33f);
            SetupCommanderArt();
            SetupConsole();
            SetupAirframe();
            driveAudio = gameObject.AddComponent<AudioSource>();
            driveAudio.loop = true;
            driveAudio.playOnAwake = false;
            driveAudio.clip = DriveLoop();
            driveAudio.volume = 0;
        }

        void BuildCabin(Transform view)
        {
            Loft("Painel de voo", view, forgedSkin, new[] {
                new Vector3(1.85f, -0.85f, 1.02f), new Vector3(1.92f, -0.76f, 1.43f),
                new Vector3(1.81f, -0.78f, 1.87f), new Vector3(1.60f, -0.88f, 2.20f)
            }, 0.24f);
            Loft("Console principal", view, instrument, new[] {
                new Vector3(0.47f, -0.72f, 1.30f), new Vector3(0.61f, -0.68f, 1.50f),
                new Vector3(0.53f, -0.72f, 1.78f)
            }, 0.15f);
            powerRail = Shape(PrimitiveType.Cube, view, new Vector3(0, -0.570f, 1.44f),
                new Vector3(0.51f, 0.012f, 0.021f), cyan).transform;
            for (int side = -1; side <= 1; side += 2)
            {
                var sill = new Vector3(side * 1.50f, -0.65f, 1.43f);
                Beam(view, sill + Vector3.up * 0.045f, new Vector3(side * 0.59f, -0.68f, 1.48f),
                    0.027f, 0.047f, alloy);
                Beam(view, new Vector3(side * 0.77f, -0.61f, 1.53f), new Vector3(side * 1.20f, -0.63f, 1.50f),
                    0.027f, 0.021f, indicator);
                for (int i = 0; i < 5; ++i)
                {
                    var button = Shape(PrimitiveType.Cube, view, new Vector3(side * (0.64f + i * 0.075f), -0.642f, 1.37f),
                        new Vector3(0.041f, 0.018f, 0.053f), i == 3 ? brass : (i == 1 ? engineHot : instrument));
                    button.transform.Rotate(9, 0, side * 5f);
                }
                for (int i = 0; i < 5; ++i)
                    Shape(PrimitiveType.Cube, view, new Vector3(side * (0.25f + i * 0.038f), -0.616f, 1.35f),
                        new Vector3(0.017f, 0.012f, 0.02f), i < 3 ? indicator : alloy);
            }
        }

        void BuildOpponentArt(Transform body, float scale, bool commander, PatrolRole role)
        {
            if (commander)
            {
                BuildCommanderArt(body, scale);
                return;
            }
            var model = Anchor("Fuselagem", body, Vector3.zero);
            model.localScale = Vector3.one * scale;
            Material livery = role == PatrolRole.Guardian ? brass : role == PatrolRole.Interceptor ? edge : armor;
            Loft("Casco", model, livery, new[] {
                new Vector3(1.09f, 0, -3.38f), new Vector3(1.52f, 0.13f, -2.18f),
                new Vector3(1.49f, 0.22f, 0.08f), new Vector3(0.76f, 0.02f, 2.1f),
                new Vector3(0.32f, 0, 3.28f)
            }, 0.49f);
            Loft("Cabine blindada", model, instrument, new[] {
                new Vector3(0.62f, 0.51f, -0.71f), new Vector3(0.67f, 0.56f, 0.02f),
                new Vector3(0.29f, 0.42f, 1.43f)
            }, 0.23f);
            float span = role == PatrolRole.Interceptor ? 3.7f : 3.1f;
            for (int side = -1; side <= 1; side += 2)
            {
                Vector3 a = new Vector3(side * 0.86f, -0.05f, 0.73f);
                Vector3 b = new Vector3(side * span, -0.13f, -1.6f);
                Vector3 c = new Vector3(side * (span - 0.38f), -0.15f, -2.62f);
                Vector3 d = new Vector3(side * 0.98f, -0.16f, -1.94f);
                Wing(model, a, b, c, d, metal, side);
                Beam(model, a + Vector3.up * 0.11f, b + Vector3.up * 0.11f, 0.14f, 0.075f, livery);
                Shape(PrimitiveType.Cube, model, b + Vector3.up * 0.08f,
                    new Vector3(0.17f, 0.10f, 0.47f), indicator);
                Shape(PrimitiveType.Capsule, model, new Vector3(side * 1.06f, 0, -2.92f),
                    new Vector3(0.55f, 1.17f, 0.65f), alloy).transform.localRotation = Quaternion.Euler(90f, 0, 0);
                Shape(PrimitiveType.Sphere, model, new Vector3(side * 1.08f, 0, -3.66f),
                    new Vector3(0.39f, 0.36f, 0.44f), role == PatrolRole.Guardian ? cyan : engineHot);
            }
        }

        void Loft(string name, Transform parent, Material material, Vector3[] sections, float height)
        {
            const int sides = 8;
            var vertices = new Vector3[sections.Length * sides + 2];
            for (int section = 0; section < sections.Length; section++)
            {
                var p = sections[section];
                for (int i = 0; i < sides; i++)
                {
                    float angle = Mathf.PI * ((i + 0.5f) * 2f / sides);
                    vertices[section * sides + i] = new Vector3(Mathf.Cos(angle) * p.x,
                        p.y + Mathf.Sin(angle) * height, p.z);
                }
            }
            vertices[vertices.Length - 2] = new Vector3(0, sections[0].y, sections[0].z);
            var end = sections[sections.Length - 1];
            vertices[vertices.Length - 1] = new Vector3(0, end.y, end.z);
            var triangles = new List<int>(sections.Length * sides * 6);
            for (int i = 0; i < sides; ++i)
            {
                int j = (i + 1) % sides;
                triangles.AddRange(new[] { vertices.Length - 2, j, i });
                int last = (sections.Length - 1) * sides;
                triangles.AddRange(new[] { vertices.Length - 1, last + i, last + j });
                for (int section = 1; section < sections.Length; section++)
                {
                    int a = (section - 1) * sides + i, b = (section - 1) * sides + j;
                    triangles.AddRange(new[] { a, b, a + sides, b, b + sides, a + sides });
                }
            }
            ArtMesh(name, parent, material, vertices, triangles.ToArray());
        }

        void Wing(Transform parent, Vector3 a, Vector3 b, Vector3 c, Vector3 d, Material material, int side)
        {
            Vector3 up = Vector3.up * 0.09f;
            var vertices = new[] { a + up, b + up, c + up, d + up, a - up, b - up, c - up, d - up };
            int[] t = { 0,1,2, 0,2,3, 4,6,5, 4,7,6, 0,4,5, 0,5,1, 1,5,6, 1,6,2,
                2,6,7, 2,7,3, 3,7,4, 3,4,0 };
            if (side < 0)
                for (int i = 0; i < t.Length; i += 3) { int last = t[i + 2]; t[i + 2] = t[i + 1]; t[i + 1] = last; }
            ArtMesh("Asa", parent, material, vertices, t);
        }

        void ArtMesh(string name, Transform parent, Material material, Vector3[] vertices, int[] triangles)
        {
            var mesh = new Mesh { name = name, vertices = vertices, triangles = triangles };
            mesh.RecalculateNormals();
            mesh.RecalculateBounds();
            MeshObject(name, mesh, material).SetParent(parent, false);
        }

        static void Beam(Transform parent, Vector3 from, Vector3 to, float width, float height, Material surface)
        {
            Vector3 delta = to - from;
            var beam = Shape(PrimitiveType.Cube, parent, (from + to) / 2f, new Vector3(width, height, delta.magnitude), surface);
            beam.transform.localRotation = Quaternion.LookRotation(delta);
        }

        void SculptRock(GameObject rock, int variant)
        {
            var filter = rock.GetComponent<MeshFilter>();
            if (stones[variant] == null)
            {
                if (!filter.sharedMesh.isReadable) return;
                var mesh = Instantiate(filter.sharedMesh);
                var points = mesh.vertices;
                for (int i = 0; i < points.Length; i++)
                {
                    var p = points[i];
                    var offset = 0.79f + Mathf.PerlinNoise(variant * 7 + p.x * 4f + p.z * 3f + 6,
                        p.y * 5f + p.z * 3f + 8) * 0.35f;
                    points[i] = p * offset;
                }
                mesh.vertices = points;
                mesh.RecalculateNormals();
                mesh.RecalculateBounds();
                stones[variant] = mesh;
                generatedMeshes.Add(mesh);
            }
            filter.sharedMesh = stones[variant];
        }

        void Debris(Vector3 point, float radius, int count = 0)
        {
            int fragments = count > 0 ? count : progress.reduceMotion ? 7 : radius > 8 ? 29 : 13;
            for (int i = 0; i < fragments && sparks.Count < 96; i++)
            {
                Vector3 direction = Random.onUnitSphere;
                float size = Random.Range(0.10f, 0.28f) * radius;
                var body = Shape(PrimitiveType.Cube, sector, point - sector.position, Vector3.one * size,
                    i % 4 == 0 ? alloy : i % 3 == 0 ? orange : engineHot).transform;
                body.rotation = Random.rotationUniform;
                sparks.Add(new Spark { Body = body, Velocity = direction * Random.Range(radius * 1.5f, radius * 5.5f),
                    Born = Time.unscaledTime, Lifetime = Random.Range(0.25f, 0.90f), Size = size });
            }
        }

        void TickPresentation()
        {
            AnimateCrew();
            float dt = Time.unscaledDeltaTime;
            impactKinetic = Mathf.MoveTowards(impactKinetic, 0f, dt * 3.4f);
            if (cockpit != null)
            {
                float tremor = progress.reduceMotion ? 0f : Mathf.Sin(Time.unscaledTime * 69f) * impactKinetic;
                cockpit.transform.localRotation = Quaternion.Euler(tremor * 0.8f, 0f, bank + tremor * 1.5f);
                if (powerRail != null)
                {
                    var scale = powerRail.localScale;
                    scale.x = 0.09f + 0.46f * throttle;
                    powerRail.localScale = scale;
                }
            }
            if (InFlight)
            {
                if (planetBody != null) planetBody.Rotate(0, dt * 0.15f, 0, Space.Self);
                if (moonBody != null) moonBody.Rotate(0, dt * 0.36f, 0, Space.Self);
                planetPaint.SetFloat("_CloudOffset", (elapsed * 0.0006f) % 1f);
            }
            RenderConsole();
            for (int i = sparks.Count - 1; i >= 0; i--)
            {
                var spark = sparks[i];
                float age = (Time.unscaledTime - spark.Born) / spark.Lifetime;
                if (age >= 1f) { Destroy(spark.Body.gameObject); sparks.RemoveAt(i); continue; }
                spark.Body.position += spark.Velocity * dt;
                spark.Body.Rotate(135 * dt, 198 * dt, 75 * dt);
                spark.Body.localScale = Vector3.one * spark.Size * (1f - age * age);
            }
            if (driveAudio == null) return;
            float speedRatio = Mathf.Clamp01(velocity.magnitude / 130f);
            float volume = InFlight ? (0.045f + speedRatio * 0.13f) * progress.sound / 100f : 0f;
            driveAudio.volume = Mathf.MoveTowards(driveAudio.volume, volume, dt * 0.35f);
            driveAudio.pitch = Mathf.Lerp(0.72f, 1.61f, speedRatio);
            if (driveAudio.volume > 0.001f && !driveAudio.isPlaying) driveAudio.Play();
            else if (driveAudio.volume <= 0.001f && driveAudio.isPlaying) driveAudio.Stop();
        }

        static Texture2D CloudTexture()
        {
            return Map(384, 192, p =>
            {
                float warp = Mathf.PerlinNoise(p.x * 3.4f + 8, p.z * 3.2f + 9) * 1.65f;
                float mass = Mathf.PerlinNoise(p.x * 4.1f + warp + 17, p.y * 8f + p.z * 5f + 11);
                float strands = Mathf.PerlinNoise(p.z * 12f + p.y * 8f + warp * 3f + 21, p.x * 6f + 13);
                float density = Mathf.SmoothStep(0f, 1f, Mathf.Clamp01((mass * 0.77f + strands * 0.23f - 0.46f) * 4.7f));
                byte v = (byte)(density * 255f);
                return new Color32(v, v, v, 255);
            });
        }

        static Texture2D LunarTexture()
        {
            var rng = new System.Random(714);
            var craters = new Vector4[22];
            for (int i = 0; i < craters.Length; i++)
            {
                float y = (float)rng.NextDouble() * 2f - 1f;
                float angle = (float)rng.NextDouble() * Mathf.PI * 2f, r = Mathf.Sqrt(1f - y*y);
                craters[i] = new Vector4(Mathf.Cos(angle) * r, y, Mathf.Sin(angle) * r,
                    0.07f + (float)rng.NextDouble() * 0.31f);
            }
            return Map(256, 128, p =>
            {
                float terrain = 0.58f + Mathf.PerlinNoise((p.x + p.y) * 9 + 15, p.z * 10 + 11) * 0.27f;
                foreach (Vector4 center in craters)
                {
                    float dx = p.x - center.x, dy = p.y - center.y, dz = p.z - center.z;
                    float ratioSq = (dx*dx + dy*dy + dz*dz) / (center.w * center.w);
                    if (ratioSq > 1.32f) continue;
                    float ratio = Mathf.Sqrt(ratioSq);
                    terrain += (ratio < 0.84f ? -0.17f * (0.84f - ratio) : 0.10f * (1f - Mathf.Abs(ratio - 0.96f) * 5f))
                        + dx * 0.13f;
                }
                byte v = (byte)(Mathf.Clamp01(terrain) * 255);
                return new Color32(v, v, v, 255);
            });
        }

        static Texture2D Map(int width, int height, System.Func<Vector3, Color32> shade)
        {
            var map = new Texture2D(width, height, TextureFormat.RGB24, true) {
                wrapModeU = TextureWrapMode.Repeat, wrapModeV = TextureWrapMode.Clamp
            };
            var pixels = new Color32[width * height];
            for (int y = 0; y < height; y++)
            {
                float latitude = (y / (height - 1f) - 0.5f) * Mathf.PI;
                float vertical = Mathf.Sin(latitude), radial = Mathf.Cos(latitude);
                for (int x = 0; x < width; x++)
                {
                    float longitude = x / (width - 1f) * Mathf.PI * 2f;
                    pixels[y * width + x] = shade(new Vector3(Mathf.Cos(longitude) * radial, vertical, Mathf.Sin(longitude) * radial));
                }
            }
            map.SetPixels32(pixels);
            map.Apply(true, true);
            return map;
        }

        static AudioClip DriveLoop()
        {
            const int rate = 22050;
            var data = new float[rate];
            for (int i = 0; i < data.Length; ++i)
            {
                float angle = i * (Mathf.PI * 2f / rate);
                data[i] = Mathf.Sin(angle * 49) * 0.42f + Mathf.Sin(angle * 102) * 0.17f +
                          Mathf.Sin(angle * 153) * (0.08f + Mathf.Sin(angle * 4f) * 0.05f);
            }
            var clip = AudioClip.Create("Propulsor", rate, 1, rate, false);
            clip.SetData(data, 0);
            return clip;
        }
    }
}
