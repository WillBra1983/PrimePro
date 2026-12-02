using System.Collections.Generic;
using UnityEngine;

namespace PrimePro.Space3D
{
    public sealed partial class SectorFlight
    {
        Material hullPlate, hullAccent, bridgeGlass, crewSuit, helmetShell, visor;
        readonly List<Transform> crewHelms = new List<Transform>(5);

        void SetupCommanderArt()
        {
            hullPlate = Paint(0.30f, 0.38f, 0.44f, 0.26f);
            hullPlate.SetFloat("_Metal", 0.68f);
            hullPlate.SetFloat("_Paneling", 0.77f);
            hullAccent = Paint(0.60f, 0.26f, 0.15f, 0.31f);
            hullAccent.SetFloat("_Paneling", 0.48f);
            crewSuit = Paint(0.14f, 0.19f, 0.24f, 0.57f);
            helmetShell = Paint(0.66f, 0.67f, 0.59f, 0.62f);
            visor = Paint(0.22f, 0.69f, 0.79f, 0.78f);
            var glass = Resources.Load<Shader>("CommanderGlass");
            if (glass != null) bridgeGlass = new Material(glass) { color = new Color(0.24f, 0.53f, 0.62f, 0.23f) };
        }

        void BuildCommanderArt(Transform body, float scale)
        {
            var frame = Anchor("Chassi do comandante", body, Vector3.zero);
            frame.localScale = Vector3.one * scale;
            Loft("Chapeamento", frame, hullPlate, new[] {
                new Vector3(1.70f, -0.13f, -5.30f), new Vector3(2.58f, -0.06f, -3.74f),
                new Vector3(2.77f, 0.09f, -1.31f), new Vector3(2.27f, 0.03f, 1.90f),
                new Vector3(1.62f, 0.02f, 3.68f), new Vector3(0.78f, -0.05f, 5.02f)
            }, 0.80f);
            Loft("Quilha", frame, graphite, new[] {
                new Vector3(0.98f, -0.65f, -4.99f), new Vector3(1.62f, -0.72f, -2.31f),
                new Vector3(1.21f, -0.68f, 2.47f), new Vector3(0.44f, -0.45f, 4.74f)
            }, 0.33f);
            Loft("Convés blindado", frame, metal, new[] {
                new Vector3(1.30f, 0.64f, -4.27f), new Vector3(1.45f, 0.74f, -2.19f),
                new Vector3(1.14f, 0.69f, 0.46f), new Vector3(0.75f, 0.57f, 2.91f)
            }, 0.42f);
            BuildBridge(frame);
            for (int side = -1; side <= 1; side += 2)
            {
                Vector3 root = new Vector3(side * 1.48f, -0.14f, 1.8f);
                Vector3 tip = new Vector3(side * 4.19f, -0.12f, -1.69f);
                Wing(frame, root, tip, new Vector3(side * 3.80f, -0.21f, -3.92f),
                    new Vector3(side * 1.57f, -0.29f, -4.0f), hullPlate, side);
                Beam(frame, root + Vector3.up * 0.15f, tip + Vector3.up * 0.17f, 0.19f, 0.12f, hullAccent);
                Beam(frame, new Vector3(side * 1.93f, 0.19f, 1.61f), new Vector3(side * 2.56f, 0.20f, -2.62f),
                    0.12f, 0.12f, alloy);
                Beam(frame, new Vector3(side * 1.55f, -0.18f, 3.0f), new Vector3(side * 0.75f, -0.21f, 4.92f),
                    0.12f, 0.09f, indicator);
                Shape(PrimitiveType.Cube, frame, tip + Vector3.up * 0.13f, new Vector3(0.27f, 0.10f, 0.31f),
                    side < 0 ? orange : green);
                for (int i = 0; i < 2; i++)
                {
                    float x = side * (1.05f + i * 1.45f);
                    var engine = Anchor("Propulsor", frame, new Vector3(x, -0.27f, -4.22f - 0.22f * i));
                    engine.localRotation = Quaternion.Euler(90f, 0f, 0f);
                    Shape(PrimitiveType.Cylinder, engine, Vector3.zero, new Vector3(1.05f, 0.92f, 1.05f), graphite);
                    Shape(PrimitiveType.Cylinder, engine, Vector3.down * 0.86f, new Vector3(0.89f, 0.13f, 0.89f), alloy);
                    Shape(PrimitiveType.Cylinder, engine, Vector3.down * 0.98f, new Vector3(0.48f, 0.06f, 0.48f), engineHot);
                }
                for (int i = 0; i < 7; i++)
                    Shape(PrimitiveType.Cube, frame, new Vector3(side * (1.75f + i * 0.071f), 0.51f, 1.20f - i * 0.61f),
                        new Vector3(0.25f, 0.08f, 0.23f), i % 3 == 0 ? indicator : graphite);
            }
        }

        void BuildBridge(Transform frame)
        {
            var deck = Anchor("Ponte de comando", frame, new Vector3(0, 0.76f, 2.23f));
            Loft("Convés da tripulação", deck, graphite, new[] {
                new Vector3(1.10f, 0.03f, -1.17f), new Vector3(1.43f, 0.06f, -0.53f),
                new Vector3(1.38f, 0.06f, 0.88f), new Vector3(0.89f, 0.03f, 1.67f)
            }, 0.13f);
            Vector3 fl = new Vector3(-1.04f, 0.19f, 1.57f), fr = new Vector3(1.04f, 0.19f, 1.57f);
            Vector3 tl = new Vector3(-1.19f, 1.49f, 0.95f), tr = new Vector3(1.19f, 1.49f, 0.95f);
            Vector3 bl = new Vector3(-1.35f, 0.22f, -0.71f), br = new Vector3(1.35f, 0.22f, -0.71f);
            Vector3 ul = new Vector3(-1.12f, 1.49f, -1.18f), ur = new Vector3(1.12f, 1.49f, -1.18f);
            ArtMesh("Teto da ponte", deck, hullPlate, new[] { tl, tr, ur, ul },
                new[] { 0, 1, 2, 0, 2, 3 });
            Beam(deck, fl, fr, 0.12f, 0.12f, graphite);
            Beam(deck, tl, tr, 0.13f, 0.12f, graphite);
            Beam(deck, ul, ur, 0.14f, 0.12f, metal);
            Beam(deck, fl, tl, 0.10f, 0.10f, alloy);
            Beam(deck, fr, tr, 0.10f, 0.10f, alloy);
            Beam(deck, ul, tl, 0.12f, 0.13f, metal);
            Beam(deck, ur, tr, 0.12f, 0.13f, metal);
            Beam(deck, bl, ul, 0.11f, 0.11f, graphite);
            Beam(deck, br, ur, 0.11f, 0.11f, graphite);
            Beam(deck, bl, fl, 0.14f, 0.11f, metal);
            Beam(deck, br, fr, 0.14f, 0.11f, metal);
            Vector3 roofLamp = (tl + tr) * 0.5f + Vector3.back * 0.14f - Vector3.up * 0.07f;
            Shape(PrimitiveType.Cube, deck, roofLamp, new Vector3(1.87f, 0.05f, 0.11f), engineHot);
            if (bridgeGlass != null)
            {
                var indices = new[] { 0, 1, 2, 0, 2, 3 };
                ArtMesh("Vigia frontal", deck, bridgeGlass, new[] { fl, fr, tr, tl }, indices);
                ArtMesh("Vigia bombordo", deck, bridgeGlass, new[] { bl, fl, tl, ul }, indices);
                ArtMesh("Vigia estibordo", deck, bridgeGlass, new[] { fr, br, ur, tr }, indices);
            }
            BuildCrewMember(deck, -0.75f, 0.46f, 0, false);
            BuildCrewMember(deck, 0.75f, 0.46f, 1, false);
            BuildCrewMember(deck, 0, -0.29f, 2, true);
            if (stage >= 12) BuildCrewMember(deck, 0.69f, -0.57f, 3, true);
        }

        void BuildCrewMember(Transform deck, float x, float z, int index, bool command)
        {
            var station = Anchor(command ? "Oficial" : "Tripulante", deck, new Vector3(x, 0.1f, z));
            station.localRotation = Quaternion.Euler(0, x * -11f, 0);
            Shape(PrimitiveType.Cube, station, new Vector3(0f, 0.44f, -0.23f), new Vector3(0.48f, 0.68f, 0.18f), metal);
            Shape(PrimitiveType.Capsule, station, new Vector3(0f, 0.51f, 0), new Vector3(0.44f, 0.32f, 0.35f), crewSuit);
            var head = Anchor("Capacete", station, new Vector3(0f, 0.92f, 0.034f));
            Shape(PrimitiveType.Sphere, head, Vector3.zero, new Vector3(0.32f, 0.37f, 0.34f), command ? brass : helmetShell);
            Shape(PrimitiveType.Sphere, head, new Vector3(0, 0.018f, 0.12f), new Vector3(0.27f, 0.138f, 0.13f), visor);
            crewHelms.Add(head);
            Shape(PrimitiveType.Cube, station, new Vector3(0f, 0.37f, 0.38f), new Vector3(0.54f, 0.43f, 0.21f), graphite);
            Shape(PrimitiveType.Cube, station, new Vector3(0f, 0.6f, 0.365f), new Vector3(0.44f, 0.040f, 0.15f),
                index % 2 == 0 ? cyan : engineHot);
            for (int i = -1; i <= 1; i += 2)
                Beam(station, new Vector3(i * 0.19f, 0.58f, 0), new Vector3(i * 0.16f, 0.47f, 0.31f),
                    0.10f, 0.10f, crewSuit);
        }

        void AnimateCrew()
        {
            if (!InFlight || progress.reduceMotion) return;
            for (int i = 0; i < crewHelms.Count; i++)
            {
                var head = crewHelms[i];
                if (head == null || !head.gameObject.activeInHierarchy) continue;
                head.localRotation = Quaternion.Euler(2.8f * Mathf.Sin(elapsed * 1.62f + i),
                    13f * Mathf.Sin(elapsed * 0.79f + i * 1.49f), 0);
            }
        }
    }
}
