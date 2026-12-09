using System.Collections.Generic;
using UnityEngine;

namespace PrimePro.Space3D
{
    public sealed partial class SectorFlight
    {
        enum ConsoleAction { Aim, Auto, Fire, Pulse, Less, More, Brake, Boost, Orbit, Pursue, Pause, Route, Calibrate, Inertia, Destination, Approach }
        const float ConsoleDepth = 1.07f;
        sealed class ConsoleKey
        {
            public ConsoleAction Action;
            public Vector2 Center, Size;
            public Transform Body, Bezel, Assembly, Cap, Lamp, GuardLeft, GuardRight;
            public TextMesh Label;
            public Renderer CapRenderer, LampRenderer;
            public bool Round;
            public Vector2 PlaneSize;
            public float PressedAt = -1f;
            public bool Held;
        }

        readonly List<ConsoleKey> consoleKeys = new List<ConsoleKey>(11);
        readonly Transform[] consoleBolts = new Transform[4];
        Transform consoleFrame, commandRail, navigationRail, consoleDeck, flightGlass, systemGlass;
        Material keyOff, keyOn, keyWarn, lampOff, safetyRed, darkGlass;
        TextMesh flightLegend, flightValues, systemLegend, systemValues;
        float displayRefresh;
        Font consoleFont;
        Rect consoleSafe;
        float consoleAspect;
        int aimFinger = -1;

        void SetupConsole()
        {
            keyOff = Paint(0.16f, 0.23f, 0.27f, 0.47f);
            keyOn = Paint(0.19f, 0.44f, 0.45f, 0.60f);
            keyWarn = Paint(0.44f, 0.28f, 0.15f, 0.57f);
            lampOff = Paint(0.10f, 0.15f, 0.17f, 0.65f);
            safetyRed = Paint(.48f, .13f, .075f, .47f);
            safetyRed.SetFloat("_Metal", .38f);
            darkGlass = Paint(.023f, .080f, .088f, .84f);
            consoleFont = GameFont.Shared;
        }

        void BuildConsole(Transform view)
        {
            consoleKeys.Clear();
            aimFinger = -1;
            consoleFrame = Anchor("Controles da cabine", view, Vector3.zero);
            var trim = ConsoleTrim();
            consoleDeck = ConsolePanel("Moldura da bancada", trim, forgedSkin);
            for (int i = 0; i < consoleBolts.Length; i++)
            {
                var screw = Shape(PrimitiveType.Cylinder, consoleFrame, Vector3.zero, new Vector3(.017f, .0035f, .017f), alloy).transform;
                screw.localRotation = Quaternion.Euler(90f, 0f, 0f);
                Shape(PrimitiveType.Cube, screw, new Vector3(0, -.88f, 0), new Vector3(.65f, .20f, .12f), keyOff);
                consoleBolts[i] = screw;
            }
            commandRail = ConsolePanel("Comandos de combate", trim, ceramicSkin);
            navigationRail = ConsolePanel("Comandos de navegação", trim, ceramicSkin);
            flightGlass = ConsolePanel("Instrumento de voo", trim, darkGlass);
            systemGlass = ConsolePanel("Instrumento de sistemas", trim, darkGlass);
            flightLegend = MakeConsoleText("VELOCIDADE  /  DESTINO", consoleFrame, new Color(.55f, .79f, .79f));
            flightValues = MakeConsoleText("000 m/s  /  000.00 km", consoleFrame, new Color(.67f, 1f, .94f));
            systemLegend = MakeConsoleText("CASCO  /  ESCUDO  /  ENERGIA  /  TEMP.", consoleFrame, new Color(.55f, .79f, .79f));
            systemValues = MakeConsoleText("100%   /   100%   /   100%   /   100%", consoleFrame, new Color(.67f, 1f, .94f));
            displayRefresh = 0;
            AddKey(ConsoleAction.Aim, "MIRA", .545f, .076f, .103f);
            AddKey(ConsoleAction.Auto, "AUTO", .68f, .076f, .116f);
            AddKey(ConsoleAction.Fire, "TIRO", .839f, .076f, .162f);
            AddKey(ConsoleAction.Pulse, "PULSO", .531f, .169f, .101f);
            AddKey(ConsoleAction.Less, "−", .62f, .169f, .052f);
            AddKey(ConsoleAction.More, "+", .683f, .169f, .052f);
            AddKey(ConsoleAction.Brake, "FREIO", .768f, .169f, .096f);
            AddKey(ConsoleAction.Boost, "IMPULSO", .886f, .169f, .112f);
            AddKey(ConsoleAction.Orbit, "ÓRBITA", .264f, .076f, .106f);
            AddKey(ConsoleAction.Pursue, "SEGUIR", .386f, .076f, .112f);
            AddKey(ConsoleAction.Pause, "PAUSA", .386f, .169f, .112f);
            AddKey(ConsoleAction.Route,"ROTA",.264f,.262f,.106f);
            AddKey(ConsoleAction.Calibrate,"CENTRAR",.386f,.262f,.112f);
            AddKey(ConsoleAction.Inertia,"INÉRCIA",.531f,.262f,.101f);
            AddKey(ConsoleAction.Destination,"DESTINO",.68f,.262f,.116f);
            AddKey(ConsoleAction.Approach,"APROXIMAR",.839f,.262f,.162f);
            consoleAspect = 0;
        }

        Transform ConsolePanel(string title, Mesh trim, Material finish)
        {
            Transform panel = Anchor(title, consoleFrame, Vector3.zero);
            panel.gameObject.AddComponent<MeshFilter>().sharedMesh = trim;
            panel.gameObject.AddComponent<MeshRenderer>().sharedMaterial = finish;
            return panel;
        }

        Mesh ConsoleTrim()
        {
            var corners = new[] {
                new Vector2(-.46f, -.5f), new Vector2(.46f, -.5f), new Vector2(.5f, -.31f), new Vector2(.5f, .29f),
                new Vector2(.45f, .5f), new Vector2(-.45f, .5f), new Vector2(-.5f, .29f), new Vector2(-.5f, -.31f)
            };
            var vertices = new Vector3[17];
            var triangles = new int[72];
            vertices[16] = new Vector3(0, 0, -.5f);
            for (int i = 0; i < 8; i++)
            {
                Vector2 p = corners[i];
                vertices[i] = new Vector3(p.x * .95f, p.y * .89f, -.5f);
                vertices[i + 8] = new Vector3(p.x, p.y, .29f);
                int j = (i + 1) % 8, t = i * 9;
                triangles[t] = 16; triangles[t + 1] = j; triangles[t + 2] = i;
                triangles[t + 3] = i; triangles[t + 4] = j; triangles[t + 5] = i + 8;
                triangles[t + 6] = i + 8; triangles[t + 7] = j; triangles[t + 8] = j + 8;
            }
            var mesh = new Mesh { name = "Moldura chanfrada", vertices = vertices, triangles = triangles };
            mesh.RecalculateNormals();
            generatedMeshes.Add(mesh);
            return mesh;
        }

        void AddKey(ConsoleAction action, string legend, float x, float y, float width)
        {
            var body = Anchor("Comando " + legend, consoleFrame, Vector3.zero);
            bool rounded = action == ConsoleAction.Fire || action == ConsoleAction.Pulse ||
                action == ConsoleAction.Less || action == ConsoleAction.More;
            bool guarded = action == ConsoleAction.Fire || action == ConsoleAction.Boost;
            var shape = rounded ? PrimitiveType.Cylinder : PrimitiveType.Cube;
            var bezel = Shape(shape, body, Vector3.zero, Vector3.one, guarded ? brass : alloy).transform;
            var assembly = Anchor("Tecla", body, Vector3.zero);
            var cap = Shape(shape, assembly, Vector3.zero, Vector3.one, guarded ? safetyRed : keyOff).transform;
            if (rounded) bezel.localRotation = cap.localRotation = Quaternion.Euler(90f, 0, 0);
            var lamp = Shape(PrimitiveType.Cube, assembly, Vector3.zero, Vector3.one, lampOff).transform;
            consoleKeys.Add(new ConsoleKey {
                Action = action, Body = body, Assembly = assembly, Bezel = bezel, Cap = cap, Lamp = lamp,
                CapRenderer = cap.GetComponent<Renderer>(), LampRenderer = lamp.GetComponent<Renderer>(),
                Label = MakeConsoleText(legend, assembly, new Color(.91f, .963f, .955f)), Round = rounded,
                GuardLeft = guarded ? Shape(PrimitiveType.Cube, body, Vector3.zero, Vector3.one, brass).transform : null,
                GuardRight = guarded ? Shape(PrimitiveType.Cube, body, Vector3.zero, Vector3.one, brass).transform : null,
                Center = new Vector2(x, y), Size = new Vector2(width, .071f)
            });
        }

        TextMesh MakeConsoleText(string legend, Transform parent, Color tint)
        {
            TextMesh text = Anchor("Instrumento " + legend, parent, Vector3.zero).gameObject.AddComponent<TextMesh>();
            text.text = legend;
            text.anchor = TextAnchor.MiddleCenter;
            text.alignment = TextAlignment.Center;
            text.fontSize = 52;
            text.characterSize = 0.022f;
            text.color = tint;
            if (consoleFont != null)
            {
                text.font = consoleFont;
                text.GetComponent<MeshRenderer>().sharedMaterial = consoleFont.material;
            }
            return text;
        }

        Vector3 ConsolePoint(Rect safe, Vector2 point)
        {
            var pixel = new Vector3(safe.xMin + point.x * safe.width, safe.yMin + point.y * safe.height, ConsoleDepth);
            return cockpit.transform.InverseTransformPoint(cockpit.ScreenToWorldPoint(pixel));
        }

        Vector2 ConsoleSize(Rect safe, Vector2 size)
        {
            Vector3 delta = ConsolePoint(safe, size) - ConsolePoint(safe, Vector2.zero);
            return new Vector2(Mathf.Abs(delta.x), Mathf.Abs(delta.y));
        }

        void LayoutConsole()
        {
            if (cockpit == null || consoleFrame == null) return;
            Rect safe = cockpit.targetTexture != null
                ? new Rect(0, 0, cockpit.targetTexture.width, cockpit.targetTexture.height)
                : PrimePro.Space3D.GameScreen.SafeArea;
            if (safe.width < 1 || safe.height < 1 || (safe == consoleSafe && Mathf.Approximately(consoleAspect, cockpit.aspect))) return;
            consoleSafe = safe;
            consoleAspect = cockpit.aspect;
            SetRail(consoleDeck, new Vector2(.577f, .216f), new Vector2(.752f, .391f), .059f);
            for (int i = 0; i < consoleBolts.Length; i++)
            {
                var mount = new Vector2(i % 2 == 0 ? .218f : .936f, i < 2 ? .030f : .399f);
                consoleBolts[i].localPosition = ConsolePoint(safe, mount) + Vector3.forward * .031f;
            }
            SetRail(commandRail, new Vector2(.703f, .119f), new Vector2(.477f, .188f));
            SetRail(navigationRail, new Vector2(.326f, .119f), new Vector2(.252f, .188f));
            SetRail(flightGlass, new Vector2(.333f, .357f), new Vector2(.224f, .085f));
            SetRail(systemGlass, new Vector2(.707f, .357f), new Vector2(.455f, .085f));
            PlaceReadout(flightLegend, .333f, .379f, .197f, .019f);
            PlaceReadout(flightValues, .333f, .340f, .198f, .032f);
            PlaceReadout(systemLegend, .707f, .379f, .409f, .020f);
            PlaceReadout(systemValues, .707f, .340f, .401f, .031f);
            foreach (var key in consoleKeys)
            {
                key.Body.localPosition = ConsolePoint(safe, key.Center);
                key.Body.localRotation = Quaternion.Euler(-13f, (key.Center.x - .57f) * 21f, 0);
                key.PlaneSize = ConsoleSize(safe, key.Size);
                var size = key.PlaneSize;
                float face = key.Round ? Mathf.Min(size.x, size.y * 1.52f) : size.x;
                key.Bezel.localScale = key.Round ? new Vector3(face * 1.10f, .017f, size.y * 1.13f) :
                    new Vector3(face * 1.02f, size.y * 1.10f, .034f);
                key.Cap.localScale = key.Round ? new Vector3(face * .92f, .014f, size.y * .87f) :
                    new Vector3(face * .89f, size.y * .79f, .022f);
                if (key.GuardLeft != null)
                {
                    SetGuard(key.GuardLeft, -1, face, size.y);
                    SetGuard(key.GuardRight, 1, face, size.y);
                }
                key.Lamp.localPosition = new Vector3(0, -size.y * .27f, -.011f);
                key.Lamp.localScale = new Vector3(face * .27f, size.y * .093f, .011f);
                key.Label.transform.localPosition = new Vector3(0, size.y * .08f, -.017f);
                FitConsoleText(key.Label, new Vector2(face * .70f, size.y * .42f));
            }
        }

        static void SetGuard(Transform guard, int side, float width, float height)
        {
            guard.localPosition = new Vector3(side * width * .57f, 0, -.021f);
            guard.localScale = new Vector3(width * .08f, height * .84f, .039f);
        }

        void PlaceReadout(TextMesh display, float x, float y, float width, float height)
        {
            display.transform.localPosition = ConsolePoint(consoleSafe, new Vector2(x, y)) + Vector3.forward * .004f;
            FitConsoleText(display, ConsoleSize(consoleSafe, new Vector2(width, height)));
        }

        static void FitConsoleText(TextMesh label, Vector2 size)
        {
            Vector3 natural = label.GetComponent<Renderer>().localBounds.size;
            float fit = Mathf.Min(size.x / Mathf.Max(.001f, natural.x), size.y / Mathf.Max(.001f, natural.y));
            label.transform.localScale = Vector3.one * Mathf.Clamp(fit, .005f, 1.4f);
        }

        void SetRail(Transform rail, Vector2 center, Vector2 span, float depth = .032f)
        {
            Vector2 size = ConsoleSize(consoleSafe, span);
            rail.localPosition = ConsolePoint(consoleSafe, center) + Vector3.forward * depth;
            rail.localScale = new Vector3(size.x, size.y, .048f);
        }

        ConsoleKey KeyAt(Vector2 screenPosition)
        {
            if (cockpit == null || consoleFrame == null) return null;
            Ray ray = cockpit.ScreenPointToRay(screenPosition);
            foreach (var key in consoleKeys)
            {
                Vector3 origin = key.Body.InverseTransformPoint(ray.origin);
                Vector3 direction = key.Body.InverseTransformDirection(ray.direction);
                if (direction.z <= .001f) continue;
                float t = (-.02f - origin.z) / direction.z;
                if (t <= 0) continue;
                Vector3 hit = origin + direction * t;
                if (Mathf.Abs(hit.x) <= key.PlaneSize.x * .53f && Mathf.Abs(hit.y) <= key.PlaneSize.y * .57f) return key;
            }
            return null;
        }

        void ReadConsole()
        {
            LayoutConsole();
            manualHeld = boostHeld = brakes = false;
            foreach (var key in consoleKeys) key.Held = false;
            if (!Application.isMobilePlatform)
            {
                if (Input.GetMouseButton(0)) UseKey(KeyAt(Input.mousePosition), Input.GetMouseButtonDown(0));
                return;
            }
            bool aimingTouchPresent = false;
            for (int i = 0; i < Input.touchCount; i++)
            {
                Touch touch = Input.GetTouch(i);
                if (touch.phase == TouchPhase.Ended || touch.phase == TouchPhase.Canceled) continue;
                ConsoleKey key = KeyAt(touch.position);
                if (key != null && touch.fingerId != aimFinger)
                {
                    UseKey(key, touch.phase == TouchPhase.Began);
                    continue;
                }
                if (!autoAim && (touch.fingerId == aimFinger ||
                    (aimFinger < 0 && touch.phase == TouchPhase.Began && InWindshield(touch.position))))
                {
                    aimFinger = touch.fingerId;
                    aimingTouchPresent = true;
                    AimManualAt(touch.position);
                }
            }
            if (!aimingTouchPresent || autoAim) aimFinger = -1;
        }

        void UseKey(ConsoleKey key, bool began)
        {
            if (key == null || !InFlight) return;
            key.Held = true;
            if (key.Action == ConsoleAction.Fire) manualHeld = true;
            if (key.Action == ConsoleAction.Brake) brakes = true;
            if (key.Action == ConsoleAction.Boost) boostHeld = true;
            if (!began) return;
            key.PressedAt = Time.unscaledTime;
            switch (key.Action)
            {
                case ConsoleAction.Destination:NextDestination();break;
                case ConsoleAction.Approach:ToggleApproach();break;
                case ConsoleAction.Route:ToggleRoutePilot();break;
                case ConsoleAction.Calibrate:calibrated=false;Notify("Inclinação recentrada");break;
                case ConsoleAction.Inertia:inertia=!inertia;progress.inertialFlight=inertia;SaveProgress();break;
                case ConsoleAction.Aim: autoAim = !autoAim; break;
                case ConsoleAction.Auto: cannon.ToggleAuto(); break;
                case ConsoleAction.Fire: manualShot = true; break;
                case ConsoleAction.Pulse: pulseShot = true; break;
                case ConsoleAction.Less: throttle = Mathf.Max(0, throttle - .14f); break;
                case ConsoleAction.More: throttle = Mathf.Min(1, throttle + .14f); break;
                case ConsoleAction.Orbit: ToggleOrbit(); break;
                case ConsoleAction.Pursue: TogglePursuit(); break;
                case ConsoleAction.Pause: TogglePause(); break;
            }
        }

        void RenderConsole()
        {
            if (consoleFrame == null) return;
            consoleFrame.gameObject.SetActive(InFlight);
            if (!InFlight) return;
            LayoutConsole();
            if (Time.unscaledTime >= displayRefresh)
            {
                displayRefresh = Time.unscaledTime + .12f;
                flightValues.text=Destination==null?$"{velocity.magnitude:0} m/s":$"{velocity.magnitude:0} m/s / {SurfaceDistance(Destination):0} m";
                flightLegend.text=Destination==null?"VELOCIDADE":"VELOCIDADE / "+Destination.Name.ToUpperInvariant();
                systemValues.text = $"{hull * 100f / MaxHull:0}%   /   {shield:0}%   /   {energy:0}%   /   {cannon.Heat:0}%";
                systemValues.color = hull < 40 || cannon.Cooling ? new Color(1f, .70f, .38f) : new Color(.67f, 1f, .94f);
            }
            foreach (var key in consoleKeys)
            {
                bool active = key.Held || (key.Action==ConsoleAction.Approach&&approachBody)||(key.Action==ConsoleAction.Route&&routePilot)||(key.Action==ConsoleAction.Inertia&&inertia)||
                    (key.Action == ConsoleAction.Orbit && orbitActive) ||
                    (key.Action == ConsoleAction.Pursue && pursuitTarget != null) ||
                    (key.Action == ConsoleAction.Aim && autoAim) ||
                    (key.Action == ConsoleAction.Auto && cannon.Auto) ||
                    (key.Action == ConsoleAction.Fire && elapsed < muzzleFlashUntil);
                bool warm = (key.Action == ConsoleAction.Auto && cannon.Auto && cannon.Cooling) ||
                    (key.Action == ConsoleAction.Pulse && pulseCooldown > 0);
                bool guarded = key.GuardLeft != null;
                key.CapRenderer.sharedMaterial = warm ? keyWarn : guarded ? safetyRed : active ? keyOn : keyOff;
                key.LampRenderer.sharedMaterial = warm ? engineHot : active ? cyan : lampOff;
                key.Assembly.localPosition = Vector3.forward *
                    (key.Held || Time.unscaledTime < key.PressedAt + .12f ? -.010f : -.020f);
                if (key.Action == ConsoleAction.Aim || key.Action == ConsoleAction.Auto ||
                    key.Action == ConsoleAction.Orbit || key.Action == ConsoleAction.Pursue)
                    key.Assembly.localRotation = Quaternion.Euler(active ? 7f : -7f, 0, 0);
            }
        }
    }
}
