using System.Collections.Generic;
using UnityEngine;

namespace PrimePro.Space3D
{
    public sealed partial class SectorFlight
    {
        Material cyan, orange, green, metal, edge, armor, planetPaint, moonPaint, dust, starsPaint;
        Texture2D planetMap, cloudMap, lunarMap;
        readonly Texture2D[] observedPlanets = new Texture2D[5];
        Material observedSky;
        Material planetLimb, saturnBands;
        Texture2D photoSky, earthNight, earthClouds;
        bool photoSkyActive;
        GameObject earthStation;
        Material stationPanels, stationTruss, stationModules;
        Shader surface;
        AudioSource audioOut;
        AudioClip shotCue, shieldCue, hitCue, pickupCue, alertCue, victoryCue;
        readonly List<Flash> flashes = new List<Flash>();
        struct Flash { public Transform item; public float birth, radius; }

        void SetupPresentation()
        {
            foreach (var camera in Camera.allCameras) camera.enabled = false;
            foreach (var listener in FindObjectsOfType<AudioListener>()) listener.enabled = false;
            surface = Resources.Load<Shader>("OrbitalSurface");
            cyan = Paint(0.25f, 0.90f, 1f, 1f);
            orange = Paint(1f, 0.42f, 0.18f, 1f);
            green = Paint(0.37f, 0.95f, 0.64f, 1f);
            metal = Paint(0.18f, 0.24f, 0.30f, 0.21f);
            edge = Paint(0.36f, 0.43f, 0.48f, 0.23f);
            armor = Paint(0.62f, 0.20f, 0.12f, 0.2f);
            planetPaint = Paint(1f, 1f, 1f);
            planetPaint.SetFloat("_Rim", 0.55f);
            planetPaint.SetFloat("_Metal", 0.12f);
            planetPaint.SetFloat("_Planet", 1f);
            moonPaint = Paint(0.56f, 0.58f, 0.61f);
            moonPaint.SetFloat("_Grain",.23f);
            dust=Paint(.37f,.33f,.29f,.12f);dust.SetFloat("_Grain",.35f);
            starsPaint=Paint(.63f,.75f,.89f,1);
            // Lightweight scenic art. Vehicle materials keep their detailed finish.
            lunarMap = null; photoSky = null; observedSky = null;
            var atmosphereShader = Resources.Load<Shader>("PlanetLimb");
            if(atmosphereShader)planetLimb=new Material(atmosphereShader);
            audioOut = gameObject.AddComponent<AudioSource>();
            audioOut.playOnAwake = false;
            shotCue = Cue("Pulse", 0.115f, 470f, 168f, 0.14f);
            shieldCue = Cue("Shield", 0.22f, 260f, 540f, 0.42f);
            hitCue = Cue("Hit", 0.24f, 143f, 47f, 0.47f);
            pickupCue = Cue("Cargo", 0.25f, 440f, 690f, 0.08f);
            alertCue = Cue("Alert", 0.58f, 180f, 227f, 0.12f);
            victoryCue = Cue("Clear", 0.92f, 291f, 462f, 0.04f);
            SetupArt();
        }

        void BuildWorld()
        {
            pilot = Anchor("Nave do piloto", sector, Vector3.zero);
            pilot.gameObject.layer = 10;
            pilot.gameObject.AddComponent<SphereCollider>().radius = 1.4f;
            muzzle = Anchor("Emissor", pilot, new Vector3(0f, -0.29f, 2.4f));
            var view = Anchor("Cabine", pilot, Vector3.zero);
            cockpit = view.gameObject.AddComponent<Camera>();
            view.gameObject.AddComponent<AudioListener>();
            cockpit.clearFlags = CameraClearFlags.SolidColor;
            int zone = SpaceCampaign.Zone(stage);
            cockpit.backgroundColor = zone == 1 ? new Color(0.035f, 0.044f, 0.072f)
                : zone == 2 ? new Color(0.026f, 0.020f, 0.022f) : new Color(0.009f, 0.016f, 0.029f);
            cockpit.nearClipPlane = 0.08f;
            cockpit.farClipPlane = 6400f;
            cockpit.fieldOfView = 58f;
            BuildCabin(view);
            BuildAirframe(view);
            BuildConsole(view);

            BuildJourneyWorld();
            flashes.Clear();
            sparks.Clear();
            crewHelms.Clear();
            impactKinetic = shieldFlashUntil = 0;
            Physics.SyncTransforms();
            if(!AtmosphericFlight)BuildDrifters();
            Physics.SyncTransforms();
            PopulateCombat();
            BuildNavigation();
            BuildPrimeSignals();
        }

        Mesh PlanetGeometry()
        {
            const int longitude = 48, latitude = 24, stride = longitude + 1;
            var points = new Vector3[stride * (latitude + 1)];
            var normals = new Vector3[points.Length];
            var uv = new Vector2[points.Length];
            var indices = new int[longitude * latitude * 6];
            for (int y = 0; y <= latitude; y++)
            {
                float v = (float)y / latitude, elevation = (v - .5f) * Mathf.PI;
                for (int x = 0; x <= longitude; x++)
                {
                    float u = (float)x / longitude, azimuth = u * Mathf.PI * 2;
                    int i = y * stride + x;
                    normals[i] = new Vector3(Mathf.Sin(azimuth) * Mathf.Cos(elevation), Mathf.Sin(elevation),
                        Mathf.Cos(azimuth) * Mathf.Cos(elevation));
                    points[i] = normals[i] * .5f;
                    uv[i] = new Vector2(u, v);
                    if (x == longitude || y == latitude) continue;
                    int t = (y * longitude + x) * 6;
                    indices[t] = i; indices[t + 1] = i + 1; indices[t + 2] = i + stride;
                    indices[t + 3] = i + 1; indices[t + 4] = i + stride + 1; indices[t + 5] = i + stride;
                }
            }
            var mesh = new Mesh { name = "Globo de alta definicao", vertices = points, normals = normals, uv = uv, triangles = indices };
            generatedMeshes.Add(mesh);
            return mesh;
        }

        Opponent SpawnOpponent(Vector3 point, int slot, bool large = false, bool escort = false)
        {
            var body = Anchor(large ? "Comandante" : escort ? "Escolta" : "Sentinela", sector, point - sector.position);
            body.rotation = Quaternion.LookRotation((pilot.position - body.position).normalized);
            body.gameObject.layer = 9;
            float ratio = large ? 2.95f + stage * 0.023f : escort ? 1.05f : 0.88f;
            float radius = 3.65f * ratio;
            var collider = body.gameObject.AddComponent<SphereCollider>();
            collider.radius = radius;
            PatrolRole role = large ? PatrolRole.Guardian : mission.Role(slot, escort);
            BuildOpponentArt(body, ratio, large, role);
            var gunAnchor = Anchor("Canhao", body, Vector3.forward * (large ? ratio * 5.20f : radius + 0.8f));
            int health = large ? SpaceCampaign.BossHull(stage) : 30 + stage * (escort ? 2 : 1);
            var enemy = new Opponent { body = body, muzzle = gunAnchor, health = health, maximum = health,
                slot = slot, boss = large, escort = escort, radius = radius, cooldown = 1f + 0.18f * slot, role = role };
            opponents.Add(enemy);
            targets.Add(collider, enemy);
            if (large)
            {
                enemy.secondaryHitboxes = new Collider[] {
                    CommanderHitbox(body, new Vector3(0, -0.21f, -3.7f) * ratio, new Vector3(5.7f, 1.7f, 3.2f) * ratio),
                    CommanderHitbox(body, new Vector3(0, 0.56f, 3.43f) * ratio, new Vector3(2.9f, 1.77f, 2.9f) * ratio)
                };
                foreach (var hitbox in enemy.secondaryHitboxes) targets.Add(hitbox, enemy);
            }
            return enemy;
        }

        static Collider CommanderHitbox(Transform body, Vector3 center, Vector3 size)
        {
            var zone = Anchor("Colisão do casco", body, center).gameObject;
            zone.layer = 9;
            var hitbox = zone.AddComponent<BoxCollider>();
            hitbox.size = size;
            return hitbox;
        }

        void BuildStation(Vector3 point)
        {
            if (SpaceCampaign.Zone(stage) == 4 && earthStation != null)
            {
                var model = Instantiate(earthStation, Anchor("Estacao Espacial Internacional", sector, point), false);
                model.transform.localRotation = Quaternion.Euler(9f, 22f, -84f);
                model.transform.localScale = Vector3.one * 2.35f;
                foreach (var part in model.GetComponentsInChildren<MeshFilter>())
                {
                    var renderer = part.GetComponent<MeshRenderer>();
                    if (renderer == null || part.sharedMesh == null) continue;
                    string name = part.name + " " + part.sharedMesh.name;
                    renderer.sharedMaterial = name.Contains("Solar") ? stationPanels :
                        name.Contains("Truss") ? stationTruss : stationModules;
                    part.gameObject.layer = 8;
                    part.gameObject.AddComponent<MeshCollider>().sharedMesh = part.sharedMesh;
                }
                return;
            }
            var station = Anchor("Estacao orbital", sector, point);
            Shape(PrimitiveType.Cylinder, station, new Vector3(0, -13, 0), new Vector3(10, 22, 10), edge, 8);
            MakeRing(point, Quaternion.identity, 31f, 34f, edge);
            for (int j = 0; j < 6; j++)
            {
                var arm = Anchor("Modulo", station, Vector3.zero);
                arm.localRotation = Quaternion.Euler(0, j * 60, 0);
                Shape(PrimitiveType.Cube, arm, new Vector3(20f, 0, 0), new Vector3(39, 2.3f, 3.2f), metal, 8);
                Shape(PrimitiveType.Cube, arm, new Vector3(38, 0, 0), new Vector3(11, 8, 8), edge, 8);
                Shape(PrimitiveType.Sphere, arm, new Vector3(38, 4, 0), Vector3.one * 2f, cyan);
            }
        }

        void MakeRing(Vector3 point, Quaternion orientation, float inner, float outer, Material material)
        {
            const int count = 144;
            var vertices = new Vector3[count * 2];
            const int step = 12;
            var triangles = new int[count * step];
            for (int i = 0; i < count; ++i)
            {
                float angle = i * Mathf.PI * 2f / count;
                var p = new Vector3(Mathf.Cos(angle), 0, Mathf.Sin(angle));
                int a = i * 2, b = (a + 2) % vertices.Length, j = i * step;
                vertices[a] = p * inner; vertices[a + 1] = p * outer;
                triangles[j] = a; triangles[j+1] = a+1; triangles[j+2] = b;
                triangles[j+3] = a+1; triangles[j+4] = b+1; triangles[j+5] = b;
                for (int k = 0; k < 6; k += 3)
                {
                    triangles[j + 6 + k] = triangles[j + k];
                    triangles[j + 7 + k] = triangles[j + k + 2];
                    triangles[j + 8 + k] = triangles[j + k + 1];
                }
            }
            var mesh = new Mesh { vertices = vertices, triangles = triangles };
            var normals = new Vector3[vertices.Length];
            for (int i = 0; i < normals.Length; i++) normals[i] = Vector3.up;
            mesh.normals = normals;
            var ring = MeshObject("Anel", mesh, material);
            ring.SetPositionAndRotation(point, orientation);
            int zone = SpaceCampaign.Zone(stage);
            if (outer < 100f || zone == 3) { ring.gameObject.layer = 8; ring.gameObject.AddComponent<MeshCollider>().sharedMesh = mesh; }
        }

        void BuildStars(System.Random random)
        {
            if (observedSky != null)
            {
                starField = Shape(PrimitiveType.Sphere, sector, Vector3.zero,
                    Vector3.one * 9160f, observedSky).transform;
                starField.GetComponent<MeshFilter>().sharedMesh = PlanetGeometry();
                starField.localRotation = Quaternion.Euler(11 + SpaceCampaign.Zone(stage) * 13, 17 + stage * 11, -27);
                starField.name = "Mapa celeste";
                BuildStellarPoints(starField, random);
                photoSkyActive = photoSky != null;
                return;
            }
            const int count = 1180;
            var points = new Vector3[count * 3];
            var triangles = new int[points.Length];
            for (int i = 0; i < count; ++i)
            {
                float h = (float)random.NextDouble() * 2 - 1, angle = (float)(random.NextDouble() * Mathf.PI * 2);
                float radial = Mathf.Sqrt(1 - h * h);
                var n = new Vector3(Mathf.Sin(angle) * radial, h, Mathf.Cos(angle) * radial);
                Vector3 right = Vector3.Cross(n, Vector3.up).normalized, up = Vector3.Cross(n, right);
                float s = 1.35f + i % 8 * 0.47f;
                Vector3 center = n * 4580;
                int j = i * 3;
                points[j] = center + up * s;
                points[j + 1] = center + (right - up) * s;
                points[j + 2] = center - (right + up) * s;
                triangles[j] = j; triangles[j+1] = j+1; triangles[j+2] = j+2;
            }
            starField = MeshObject("Esfera celeste", new Mesh { vertices = points, triangles = triangles }, starsPaint);
        }

        static Texture2D LoadAstronomy(string resource)
        {
            var texture = Resources.Load<Texture2D>("Astro/" + resource);
            if (texture != null)
            {
                texture.wrapModeU = TextureWrapMode.Repeat;
                texture.wrapModeV = TextureWrapMode.Clamp;
                texture.filterMode = FilterMode.Trilinear;
                texture.anisoLevel = 4;
            }
            return texture;
        }

        Transform MeshObject(string title, Mesh mesh, Material material)
        {
            var node = Anchor(title, sector, Vector3.zero);
            node.gameObject.AddComponent<MeshFilter>().sharedMesh = mesh;
            node.gameObject.AddComponent<MeshRenderer>().sharedMaterial = material;
            generatedMeshes.Add(mesh);
            return node;
        }

        readonly List<Mesh> generatedMeshes = new List<Mesh>();
        void ReleaseGeometry()
        {
            foreach (var mesh in generatedMeshes) Destroy(mesh);
            generatedMeshes.Clear();
            System.Array.Clear(stones, 0, stones.Length);
        }

        Texture2D PlanetTexture(int zone)
        {
            const int width = 512, height = 256;
            var texture = new Texture2D(width, height, TextureFormat.RGB24, true);
            var pixels = new Color32[width * height];
            Color ocean = zone == 4 ? new Color(0.055f, 0.23f, 0.39f) : new Color(0.10f, 0.19f, 0.27f);
            Color land = zone == 4 ? new Color(0.31f, 0.40f, 0.28f) : new Color(0.47f, 0.32f + zone * 0.058f, 0.22f);
            for (int y = 0; y < height; y++)
            {
                float lat = (y / (height - 1f) - 0.5f) * Mathf.PI, vertical = Mathf.Sin(lat), r = Mathf.Cos(lat);
                for (int x = 0; x < width; x++)
                {
                    float lon = x * Mathf.PI * 2f / (width - 1f);
                    float u = Mathf.Cos(lon) * r, v = Mathf.Sin(lon) * r;
                    float continent = (Mathf.PerlinNoise(u * 2 + 5, vertical * 2 + 9) + Mathf.PerlinNoise(v * 2 + 11, (u + vertical) * 1.4f + 13)) * 0.5f;
                    float grain = Mathf.PerlinNoise((u + v) * 12 + 25, vertical * 12 + 35);
                    float terrain = continent + grain * 0.12f;
                    float coast = Mathf.SmoothStep(0, 1, Mathf.Clamp01((terrain - 0.50f) * 12f));
                    Color tone = zone == 3 ?
                        Color.Lerp(ocean, land, Mathf.Sin(vertical * 67 + continent * 8) * 0.24f + 0.52f + grain * 0.19f) :
                        Color.Lerp(ocean, land, coast) * (0.83f + grain * 0.31f);
                    if (zone != 3)
                    {
                        float shore = Mathf.Max(0f, 1f - Mathf.Abs(terrain - 0.53f) * 46f) * 0.37f;
                        tone = Color.Lerp(tone, new Color(0.23f, 0.44f, 0.45f), shore);
                        tone = Color.Lerp(tone, new Color(0.82f, 0.87f, 0.9f),
                            Mathf.Clamp01((Mathf.Abs(vertical) - 0.84f + grain * 0.04f) * 5f));
                    }
                    pixels[y * width + x] = tone;
                }
            }
            texture.SetPixels32(pixels);
            texture.Apply(true, true);
            return texture;
        }

        Material Paint(float r, float g, float b, float glow = 0)
        {
            var material = new Material(surface != null ? surface : Shader.Find("Unlit/Color"));
            material.color = new Color(r, g, b);
            if (material.HasProperty("_Glow")) material.SetFloat("_Glow", glow);
            return material;
        }

        static Transform Anchor(string name, Transform parent, Vector3 position)
        {
            var node = new GameObject(name).transform;
            node.SetParent(parent, false);
            node.localPosition = position;
            return node;
        }

        static GameObject Shape(PrimitiveType kind, Transform parent, Vector3 point, Vector3 scale, Material material, int layer = 0)
        {
            var node = GameObject.CreatePrimitive(kind);
            node.layer = layer;
            node.transform.SetParent(parent, false);
            node.transform.localPosition = point;
            node.transform.localScale = scale;
            node.GetComponent<Renderer>().sharedMaterial = material;
            if (layer == 0) node.GetComponent<Collider>().enabled = false;
            return node;
        }

        void Burst(Vector3 point, float radius)
        {
            var glow = Shape(PrimitiveType.Sphere, sector, point - sector.position, Vector3.one, orange);
            flashes.Add(new Flash { item = glow.transform, birth = Time.unscaledTime, radius = radius });
            Debris(point, radius);
            PlayCue(hitCue);
        }

        void LateUpdate()
        {
            if (!started) return;
            TickPresentation();
            DrawMotionField();
            for (int i = flashes.Count - 1; i >= 0; i--)
            {
                var f = flashes[i];
                float progress = (Time.unscaledTime - f.birth) / 0.36f;
                if (progress >= 1) { Destroy(f.item.gameObject); flashes.RemoveAt(i); }
                else f.item.localScale = Vector3.one * f.radius * Mathf.Sin(progress * Mathf.PI);
            }
        }

        static AudioClip Cue(string name, float seconds, float high, float low, float noise)
        {
            const int rate = 22050;
            var samples = new float[Mathf.RoundToInt(seconds * rate)];
            var random = new System.Random(73);
            float phase = 0;
            for (int i = 0; i < samples.Length; i++)
            {
                float t = i / (float)samples.Length;
                phase += 2f * Mathf.PI * Mathf.Lerp(high, low, t) / rate;
                float amplitude = Mathf.Min(1f, t * 45f) * (1f - t) * (1f - t);
                samples[i] = (Mathf.Sin(phase) * (1f - noise) + (float)(random.NextDouble() * 2 - 1) * noise) * amplitude * 0.54f;
            }
            var clip = AudioClip.Create(name, samples.Length, 1, rate, false);
            clip.SetData(samples, 0);
            return clip;
        }

        void PlayCue(AudioClip clip)
        {
            if (audioOut != null && clip != null && progress.sound > 0)
                audioOut.PlayOneShot(clip, progress.sound * 0.008f);
        }
    }
}
