using UnityEngine;

namespace PrimePro.Space3D
{
    public sealed partial class SectorFlight
    {
        static readonly Color Ink = new Color(0.88f, 0.94f, 0.97f);
        static readonly Color Signal = new Color(0.39f, 0.89f, 0.93f);
        static readonly Color Hazard = new Color(1f, 0.53f, 0.31f);
        static readonly Color NavigationGold = new Color(0.98f, 0.8f, 0.45f);
        static readonly Color Panel = new Color(0.046f, 0.079f, 0.112f, 0.93f);
        GUIStyle heading, caption, micro, rightText, centered, button, activeButton, briefingText, warningText;
        Texture2D radarCraft, radarGlass;
        Vector2 missionScroll;
        bool minimalHud, settingsOpen, storyOpen;
        Vector2 storyScroll;

        static float HudUnit(Rect safe) => Mathf.Max(0.25f, Mathf.Min(safe.height / 398f, safe.width / 620f));

        static bool InWindshield(Vector2 screenPoint)
        {
            float x = screenPoint.x / Mathf.Max(1, Screen.width), y = screenPoint.y / Mathf.Max(1, Screen.height);
            return x > 0.34f && x < 0.85f && y > 0.45f && y < 0.74f;
        }

        void OnGUI()
        {
            if (!started || cockpit == null) return;
            PrimePro.Space3D.GameFont.ApplyGUI();
            if (heading == null) SetupHudStyles();
            MobileAppEntry.MarkReady("Campanha espacial");
            Rect safe = PrimePro.Space3D.GameScreen.SafeArea;
            float unit = HudUnit(safe);
            float left = safe.xMin / unit, right = safe.xMax / unit;
            float top = (Screen.height - safe.yMax) / unit, bottom = (Screen.height - safe.yMin) / unit;
            var matrix = GUI.matrix;
            try
            {
                GUI.matrix = Matrix4x4.Scale(new Vector3(unit, unit, 1f));
                if (shieldFlashUntil > Time.unscaledTime && !progress.reduceMotion)
                {
                    var tone = new Color(0.42f, 0.85f, 0.98f, 0.58f * (shieldFlashUntil - Time.unscaledTime) / 0.24f);
                    Fill(new Rect(left, top, right - left, 3), tone);
                    Fill(new Rect(left, bottom - 3, right - left, 3), tone);
                }
                DrawHud(left + 16, top + 14, right, bottom, unit);
                if (!InFlight && Time.unscaledTime >= resultAt) DrawOverlay((left + right) / 2f - 183f, top + 110f);
            }
            finally { GUI.matrix = matrix; }
        }

        void DrawHud(float x, float y, float right, float bottom, float unit)
        {
            string title = SpaceCampaign.Label(stage) + "  /  " + mission.LandscapeName;
            Fill(new Rect(x, y + 2, 2, 38), Signal);
            GUI.Label(new Rect(x + 9, y, 230, 20), title, caption);
            GUI.Label(new Rect(x + 9, y + 22, 215, 17), $"{score:N0} pts  /  VIDAS +{reserves}", micro);
            if (!InFlight && Time.unscaledTime >= resultAt && GUI.Button(new Rect(right - 94, y, 78, 35), "Fases", button))
            {
                if (settingsOpen) CloseSettings();
                missionPicker = !missionPicker;
                missionScroll = Vector2.zero;
            }
            if (!InFlight)
            {
                if (CampaignEntry.Instance != null && GUI.Button(new Rect(right - 198, y, 98, 35), "Campanha", button))
                    CampaignEntry.RequestMenu();
                return;
            }
            if (orbitActive&&journeyPoints==null)
            {
                string state = orbitCaptured ? $"ÓRBITA  {orbitTurn / 360f:P0}   /   VOLTAS {orbitLaps}" : "APROXIMAÇÃO ORBITAL";
                GUI.Label(new Rect(x + 9, y + 50, 185, 18), state, micro);
                GUI.Label(new Rect(x + 9, y + 68, 170, 18), $"ALTITUDE  {orbitAltitude:0} m", micro);
            }
            string objective = bossDeployed ? SpaceCampaign.Label(stage) + "  /  " + SpaceCampaign.Prime(stage) +
                (Shielded(boss) ? "  /  Blindado" : "") : "Patrulha  /  " + opponents.Count;
            GUI.Label(new Rect(right - 280, y + 41, 264, 22), objective, rightText);
            if (boss != null && boss.health > 0)
                Meter(new Rect(right - 202, y + 65, 185, 4), boss.health * 100f / boss.maximum, Hazard);
            if (radarTarget != null)
            {
                Vector3 relative = pilot.InverseTransformPoint(radarTarget.body.position);
                string label = radarTarget == lockedTarget ? "TRAVADO" : pursuitTarget != null ? "PERSEGUINDO" : "ALVO";
                DrawHeading(new Rect(right - 241, y + 71, 225, 24), relative, label,
                    radarTarget == lockedTarget ? Signal : Ink);
            }
            if (feedbackUntil > elapsed) GUI.Label(new Rect(right - 327, y + 95, 310, 22), feedback, rightText);
            if (dangerAt > elapsed) GUI.Label(new Rect(right - 208, y + 143, 191, 20), "DISPARO A CAMINHO", warningText);

            if(journeyPoints!=null)
            {
                string route=journeyLeg>=journeyPoints.Length?"DESTINO ALCANÇADO":$"PERCURSO {journeyLeg+1}/{journeyPoints.Length} • {Vector3.Distance(pilot.position,JourneyWorld(journeyLeg)):0} m";
                GUI.Label(new Rect(x+9,y+46,240,18),route,micro);
                if(journeyLeg<journeyPoints.Length)
                    DrawHeading(new Rect(x+9,y+66,240,22),pilot.InverseTransformPoint(JourneyWorld(journeyLeg)),routePilot?"NAVEGAÇÃO AUTO":"ROTA",NavigationGold);
            }
            string task=CurrentFlightObjective();
            if(mission.RequiresSurvey)task+=$" • {scans}/3";
            if(mission.EscortFlight&&journeyTransport)task+=$" • {Vector3.Distance(pilot.position,journeyTransport.position):0} m";
            GUI.Label(new Rect(x+9,y+92,270,18),task,micro);
            DrawDestinations(x+9,y+116,unit);
            DrawPrimeFlightHud(x+9,y+156,unit);
            DrawAim(unit);
            DrawSurvey(right, y, unit);
            if(Application.isMobilePlatform)DrawFlightPad(unit);
            if (!minimalHud&&!Application.isMobilePlatform) DrawRadar(new Rect(x, bottom - 102, 84, 84));
            GUI.Label(new Rect(x, bottom - (minimalHud ? 41 : 126), 86, 18), $"MOTOR  {throttle:P0}", micro);
        }

        void DrawAim(float unit)
        {
            var marker = cockpit.WorldToScreenPoint(muzzle.position + aimDirection * aimDistance);
            if (marker.z > 0f)
            {
                float x = marker.x / unit, y = (Screen.height - marker.y) / unit;
                Color tint = lockedTarget != null ? Signal : Ink;
                Fill(new Rect(x - 15, y, 9, 1.3f), tint);
                Fill(new Rect(x + 6, y, 9, 1.3f), tint);
                Fill(new Rect(x, y - 4, 1.3f, 9), tint);
                if (elapsed < muzzleFlashUntil)
                {
                    Fill(new Rect(x - 21, y - 1, 3, 3), Signal);
                    Fill(new Rect(x + 19, y - 1, 3, 3), Signal);
                }
                if (lockedTarget != null) GUI.Label(new Rect(x - 67, y + 12, 134, 17),
                    $"{Vector3.Distance(pilot.position, lockedTarget.body.position):0} m", centered);
            }
            foreach (var pickup in pickups)
            {
                if ((pickup.body.position - pilot.position).sqrMagnitude > 180f * 180f) continue;
                var p = cockpit.WorldToViewportPoint(pickup.body.position);
                if (p.z <= 0 || p.x < 0.07f || p.x > 0.93f || p.y < 0.24f || p.y > 0.86f) continue;
                GUI.Label(new Rect(p.x * Screen.width / unit - 45, (1f - p.y) * Screen.height / unit - 24, 90, 16),
                    CargoLabel(pickup), centered);
            }
        }

        static string CargoLabel(Pickup cargo)
        {
            switch (cargo.type)
            {
                case Cargo.Prime: return cargo.value.ToString();
                case Cargo.Weapon: return "Arma";
                case Cargo.Part: return "Peça";
                case Cargo.Life: return "Vida";
                default: return "Reparo";
            }
        }

        void DrawRadar(Rect box)
        {
            if (radarGlass == null) radarGlass = MakeRadarGlass();
            GUI.DrawTexture(box, radarGlass);
            var center = box.center;
            foreach (var cargo in pickups) RadarPoint(center, cargo.body.position, Signal, 3, false, false);
            if (waypoint != null) RadarPoint(center, waypoint.Body.position, NavigationGold, 5, false, false);
            foreach (var target in opponents)
                if (target != radarTarget) RadarPoint(center, target.body.position, Hazard, target.boss ? 7 : 5, true, false);
            if (radarTarget != null)
            {
                RadarPoint(center, radarTarget.body.position, Hazard, radarTarget.boss ? 8 : 6, true, true);
                Vector3 relative = pilot.InverseTransformPoint(radarTarget.body.position);
                int degrees = Mathf.RoundToInt(FlightDynamics.HeadingError(relative.x, relative.y, relative.z));
                var readout = new Rect(box.x, box.yMax + 1, box.width, 15);
                DrawSteeringArrow(new Vector2(readout.x + 22f, readout.center.y), relative, degrees, Signal);
                GUI.Label(new Rect(readout.x + 27, readout.y, 36, 14), $"{degrees}°", centered);
            }
            if (radarCraft != null)
                GUI.DrawTexture(new Rect(center.x - 7.5f, center.y - 7.5f, 15, 15), radarCraft);
        }

        static Texture2D MakeRadarGlass()
        {
            const int size = 128;
            var texture = new Texture2D(size, size, TextureFormat.RGBA32, false);
            var pixels = new Color32[size * size];
            for (int y = 0; y < size; y++)
                for (int x = 0; x < size; x++)
                {
                    float u = (x + .5f) / size * 2f - 1f, v = (y + .5f) / size * 2f - 1f;
                    float radius = Mathf.Sqrt(u * u + v * v);
                    if (radius > 1f) continue;
                    bool edge = radius > .95f || Mathf.Abs(radius - .87f) < .012f;
                    bool grid = radius < .88f && (Mathf.Abs(radius - .59f) < .013f ||
                        Mathf.Abs(radius - .31f) < .013f || Mathf.Abs(u) < .008f || Mathf.Abs(v) < .008f);
                    pixels[y * size + x] = edge ? new Color32(70, 110, 110, 235) : grid ?
                        new Color32(39, 92, 89, 239) : new Color32(7, 30, 34, 221);
                }
            texture.SetPixels32(pixels);
            texture.Apply(false, true);
            return texture;
        }

        void DrawHeading(Rect box, Vector3 relative, string label, Color tone)
        {
            int degrees = Mathf.RoundToInt(FlightDynamics.HeadingError(relative.x, relative.y, relative.z));
            Fill(box, Panel);
            DrawSteeringArrow(new Vector2(box.x + 13, box.center.y), relative, degrees, tone);
            GUI.Label(new Rect(box.x + 24, box.y, box.width - 30, box.height),
                $"{label}   {degrees}°   /   {relative.magnitude:0} m", rightText);
        }

        void DrawSteeringArrow(Vector2 pivot, Vector3 relative, int degrees, Color tone)
        {
            if (degrees == 0)
            {
                Outline(new Rect(pivot.x - 4, pivot.y - 4, 8, 8), tone);
                Fill(new Rect(pivot.x - 1, pivot.y - 1, 2, 2), tone);
                return;
            }
            var screenDirection = cockpit.transform.InverseTransformDirection(pilot.TransformDirection(relative));
            Matrix4x4 before = GUI.matrix;
            var anchor = new Vector3(pivot.x, pivot.y, 0f);
            var angle = FlightDynamics.BearingRotation(screenDirection.x, screenDirection.y);
            GUI.matrix = before * Matrix4x4.Translate(anchor) * Matrix4x4.Rotate(Quaternion.Euler(0, 0, angle))
                * Matrix4x4.Translate(-anchor);
            Fill(new Rect(pivot.x - 0.5f, pivot.y - 6, 1f, 1), tone);
            Fill(new Rect(pivot.x - 1.5f, pivot.y - 5, 3f, 1), tone);
            Fill(new Rect(pivot.x - 2.5f, pivot.y - 4, 5f, 1), tone);
            Fill(new Rect(pivot.x - 3.5f, pivot.y - 3, 7f, 1), tone);
            Fill(new Rect(pivot.x - 1f, pivot.y - 2, 2f, 7), tone);
            GUI.matrix = before;
        }

        void RadarPoint(Vector2 center, Vector3 target, Color tint, int size, bool enemy, bool tracked)
        {
            Vector3 relative = pilot.InverseTransformPoint(target);
            if (!tracked && relative.sqrMagnitude > 650f * 650f) return;
            var position = Vector2.ClampMagnitude(new Vector2(relative.x, -relative.z) / 350f, 1f);
            var side = FlightDynamics.TargetSide(relative.x, relative.y, relative.z);
            float row = position.y * 25f;
            if (side == RadarSide.Front) row = Mathf.Min(-8, row);
            else if (side == RadarSide.Rear) row = Mathf.Max(8, row);
            else if (side == RadarSide.Above || side == RadarSide.Below) row = 0;
            var xy = center + new Vector2(position.x * 34f, row);
            var blip = new Rect(xy.x - size / 2f, xy.y - size / 2f, size, size);
            if (tracked) Outline(new Rect(blip.x - 2, blip.y - 2, size + 4, size + 4), Ink);
            if (enemy && side == RadarSide.Rear) Outline(blip, tint);
            else Fill(blip, tint);
        }

        static void Outline(Rect box, Color tint)
        {
            Fill(new Rect(box.x, box.y, box.width, 1), tint);
            Fill(new Rect(box.x, box.yMax - 1, box.width, 1), tint);
            Fill(new Rect(box.x, box.y + 1, 1, box.height - 2), tint);
            Fill(new Rect(box.xMax - 1, box.y + 1, 1, box.height - 2), tint);
        }

        void DrawOverlay(float x, float y)
        {
            Fill(new Rect(x, y, 366, 252), Panel);
            Fill(new Rect(x, y, 366, 2), won ? NavigationGold : Signal);
            if(primeReportOpen&&primeReport!=null){DrawPrimeReport(x,y);return;}
            if (storyOpen) { DrawStory(x, y); return; }
            if (photoSkyActive && !missionPicker)
                GUI.Label(new Rect(x + 18, y + 229, 330, 18), earthClouds != null ?
                    "Céu: ESO/S. Brunier   /   Texturas: Solar System Scope" : "Panorama: ESO/S. Brunier", micro);
            if (settingsOpen) { DrawSettings(x, y); return; }
            if (missionPicker)
            {
                GUI.Label(new Rect(x + 18, y + 12, 320, 30), "Prime War • Campanha Mersenne", caption);
                missionScroll = GUI.BeginScrollView(new Rect(x + 18, y + 51, 330, 187),
                    missionScroll, new Rect(0, 0, 304, SpaceCampaign.Count * 37));
                for (int i = 0; i < SpaceCampaign.Count; i++)
                {
                    bool old = GUI.enabled;
                    GUI.enabled = i <= progress.unlocked;
                    bool choose = GUI.Button(new Rect(2, i * 37, 294, 33),
                        SpaceCampaign.Label(i) + (i <= progress.unlocked
                            ? $"  /  {progress.best[i]:N0} pts  /  {progress.primeStars[i]} ★" : "  /  Bloqueada"), button);
                    GUI.enabled = old;
                    if (choose) { GUI.EndScrollView(); OpenMission(i); return; }
                }
                GUI.EndScrollView();
                return;
            }
            GUI.Label(new Rect(x + 18, y + 12, 329, 34), won ? "Setor liberado" : hull <= 0 ? "Nave abatida" : mission.LandscapeName, heading);
            GUI.Label(new Rect(x + 18, y + 51, 320, 24), won || hull <= 0 ? $"{score:N0} pontos  /  {primeReport.Correct} primos identificados" :
                SpaceCampaign.Label(stage) + "  /  Comandante " + SpaceCampaign.Prime(stage), caption);
            if (won || hull <= 0)
            {
                GUI.Label(new Rect(x + 18, y + 84, 160, 22), "PRIMOS  " + primeReport.Correct + "/"+PrimeRequired, caption);
                GUI.Label(new Rect(x + 190, y + 84, 157, 22), $"TEMPO  {elapsed / 60f:0.0} min", caption);
                GUI.Label(new Rect(x + 18, y + 112, 324, 22),
                    $"{primeReport.Stars} ★   /   {primeReport.Accuracy}% precisão   /   {primeReport.Wrong} compostos", caption);
                if (won && stage < SpaceCampaign.Last && GUI.Button(new Rect(x + 18, y + 154, 166, 44), "Próxima missão", activeButton))
                    OpenMission(stage + 1);
                else if (GUI.Button(new Rect(x + 192, y + 154, 154, 44), "Repetir", button)) OpenMission(stage);
                if(primeReport!=null&&GUI.Button(new Rect(x+18,y+207,328,32),"Primos • relatório de identificação",button))primeReportOpen=true;
                return;
            }
            GUI.Label(new Rect(x + 18, y + 78, 324, 52), "Recupere "+PrimeRequired+" primos nos sinais numerados, enfrente os esquadrões e chegue à saída. Voo: WASD/inclinação. Identificar: Espaço/TIRO.", briefingText);
            if (GUI.Button(new Rect(x + 18, y + 136, 166, 42), elapsed > 0f ? "Continuar" : "Pilotar", activeButton)) TogglePause();
            if (GUI.Button(new Rect(x + 192, y + 136, 154, 42), "Calibrar", button)) calibrated = false;
            if (GUI.Button(new Rect(x + 192, y + 185, 154, 35), "Ajustes", button)) settingsOpen = true;
            if (GUI.Button(new Rect(x + 18, y + 185, 166, 35), "História e aliados", button)) storyOpen = true;
        }

        void DrawStory(float x, float y)
        {
            GUI.Label(new Rect(x + 18, y + 12, 330, 30), CampaignStory.Title, caption);
            string[] paragraphs = {
                CampaignStory.Premise, "PRÓLOGO TERRESTRE", CampaignStory.Prologue,
                "CAPÍTULO ATUAL • " + CampaignStory.Chapter(stage), mission.Name + " / " + SpaceCampaign.Label(stage),
                CampaignStory.Dispatch(stage), "ALIADOS", CampaignStory.Allies,
                "A CAMPANHA", "Terra → aviões → caças → órbita → mundos aliados → defesa da Terra. Os núcleos Mersenne conectam os capítulos. A pontuação registra seu desempenho; vencer o comandante libera a próxima missão espacial.",
                "SEGURANÇA DIGITAL", CampaignStory.Security
            };
            float contentHeight = 0;
            foreach (string paragraph in paragraphs)
                contentHeight += briefingText.CalcHeight(new GUIContent(paragraph), 296) + 14;
            storyScroll = GUI.BeginScrollView(new Rect(x + 18, y + 50, 330, 146),
                storyScroll, new Rect(0, 0, 302, contentHeight));
            float row = 0;
            foreach (string paragraph in paragraphs)
            {
                float height = briefingText.CalcHeight(new GUIContent(paragraph), 296);
                GUI.Label(new Rect(0, row, 296, height), paragraph, briefingText);
                row += height + 14;
            }
            GUI.EndScrollView();
            if (GUI.Button(new Rect(x + 18, y + 207, 330, 32), "Voltar à missão", activeButton)) storyOpen = false;
        }

        void DrawSettings(float x, float y)
        {
            GUI.Label(new Rect(x + 18, y + 12, 320, 34), "Ajustes de voo", heading);
            GUI.Label(new Rect(x + 18, y + 58, 160, 20), $"Sensibilidade {progress.sensitivity}%", caption);
            progress.sensitivity = Mathf.RoundToInt(GUI.HorizontalSlider(new Rect(x + 180, y + 64, 162, 20), progress.sensitivity, 35, 100));
            GUI.Label(new Rect(x + 18, y + 87, 160, 20), $"Volume {progress.sound}%", caption);
            progress.sound = Mathf.RoundToInt(GUI.HorizontalSlider(new Rect(x + 180, y + 93, 162, 20), progress.sound, 0, 100));
            if (GUI.Button(new Rect(x + 18, y + 119, 158, 34), inverted ? "Eixo vertical invertido" : "Eixo vertical normal", button)) inverted = !inverted;
            if (GUI.Button(new Rect(x + 190, y + 119, 154, 34), inertia ? "Voo inercial" : "Voo assistido", button)) inertia = !inertia;
            if (GUI.Button(new Rect(x + 18, y + 161, 158, 34), minimalHud ? "Painel simples" : "Painel completo", button)) minimalHud = !minimalHud;
            if (GUI.Button(new Rect(x + 190, y + 161, 154, 34), progress.reduceMotion ? "Movimento reduzido" : "Movimento normal", button))
                progress.reduceMotion = !progress.reduceMotion;
            if (GUI.Button(new Rect(x + 190, y + 205, 154, 32), "Concluir", activeButton)) CloseSettings();
        }

        void CloseSettings()
        {
            settingsOpen = false;
            progress.optionsSaved = true;
            progress.invertControl = inverted;
            progress.inertialFlight = inertia;
            progress.simpleHud = minimalHud;
            SaveProgress();
        }

        void SetupHudStyles()
        {
            heading = Text(22);
            caption = Text(13);
            micro = Text(10);
            rightText = Text(13, TextAnchor.MiddleRight);
            centered = Text(11, TextAnchor.MiddleCenter);
            radarCraft = RadarCraftTexture();
            warningText = Text(11, TextAnchor.MiddleRight);
            warningText.normal.textColor = Hazard;
            briefingText = Text(13);
            briefingText.fontStyle = FontStyle.Normal;
            briefingText.wordWrap = true;
            button = new GUIStyle(GUI.skin.button) { fontSize = 12, fontStyle = FontStyle.Bold };
            button.normal.background = Plate(new Color32(19, 37, 49, 255), new Color32(54, 74, 84, 255));
            button.hover.background = Plate(new Color32(28, 56, 69, 255), new Color32(80, 109, 114, 255));
            button.active.background = Plate(new Color32(19, 50, 57, 255), new Color32(91, 212, 225, 255));
            button.normal.textColor = button.hover.textColor = button.active.textColor = Ink;
            button.border = new RectOffset(5, 5, 5, 5);
            activeButton = new GUIStyle(button);
            activeButton.normal.background = Plate(new Color32(19, 47, 52, 255), new Color32(60, 145, 154, 255));
            activeButton.normal.textColor = Signal;
        }

        static Texture2D RadarCraftTexture()
        {
            string[] mask = {
                "...............", ".......#.......", "......###......", "......#*#......",
                ".....##*##.....", ".....#***#.....", "....##***##....", "...#*#***#*#...",
                "..#*********#..", ".#***********#.", ".###**#*#**###.", "...###...###...",
                ".....##.##.....", "...............", "..............."
            };
            // The radar is ship-relative, so the nose always points to its forward half.
            var texture = new Texture2D(15, 15, TextureFormat.RGBA32, false) { filterMode = FilterMode.Point };
            var pixels = new Color32[15 * 15];
            for (int y = 0; y < 15; y++)
                for (int x = 0; x < 15; x++)
                {
                    char cell = mask[y][x];
                    pixels[(14 - y) * 15 + x] = cell == '#' ? new Color32(93, 174, 201, 255)
                        : cell == '*' ? new Color32(204, 249, 254, 255) : new Color32(0, 0, 0, 0);
                }
            texture.SetPixels32(pixels);
            texture.Apply(false, true);
            return texture;
        }

        static Texture2D Plate(Color32 color, Color32 edge)
        {
            const int side = 16;
            var texture = new Texture2D(side, side, TextureFormat.RGBA32, false) { filterMode = FilterMode.Point };
            var pixels = new Color32[side * side];
            for (int y = 0; y < side; y++)
                for (int x = 0; x < side; x++)
                {
                    int dx = Mathf.Min(x, side - 1 - x), dy = Mathf.Min(y, side - 1 - y);
                    pixels[y * side + x] = dx + dy < 2 ? (Color32)Color.clear : dx == 0 || dy == 0 || dx + dy == 2 ? edge : color;
                }
            texture.SetPixels32(pixels);
            texture.Apply(false, true);
            return texture;
        }

        static GUIStyle Text(int size, TextAnchor align = TextAnchor.MiddleLeft)
        {
            var style = new GUIStyle(GUI.skin.label) { fontSize = size, fontStyle = FontStyle.Bold,
                alignment = align, wordWrap = false };
            style.normal.textColor = Ink;
            return style;
        }

        static void Meter(Rect rect, float value, Color tint)
        {
            Fill(rect, new Color(0.20f, 0.25f, 0.30f));
            rect.width *= Mathf.Clamp01(value / 100f);
            Fill(rect, tint);
        }

        static void Fill(Rect area, Color color)
        {
            Color old = GUI.color;
            GUI.color = color;
            GUI.DrawTexture(area, Texture2D.whiteTexture);
            GUI.color = old;
        }
    }
}
