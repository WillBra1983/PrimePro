using System.Collections.Generic;
using UnityEngine;

namespace PrimePro.Space3D
{
    public sealed partial class SectorFlight
    {
        sealed class SurveyPoint
        {
            public Transform Body;
            public int Number;
            public float Dwell;
            public bool Done;
        }

        readonly List<SurveyPoint> surveyPoints = new List<SurveyPoint>(SectorMission.ScansPerSector);
        SurveyPoint waypoint;
        int scans;

        void BuildNavigation()
        {
            surveyPoints.Clear();
            waypoint = null;
            scans = 0;
            int zone = SpaceCampaign.Zone(stage);
            var points = new[]
            {
                new Vector3(-39 + 7 * zone, 12, 190),
                new Vector3(41 + zone * 11, 27 - zone * 5, 319),
                new Vector3(172, -18 + 7 * zone, 421)
            };
            for (int i = 0; i < points.Length; ++i)
            {
                Vector3 point = FreePoint(points[i], 12f);
                var body = Anchor("Baliza de levantamento", sector, point - sector.position);
                Shape(PrimitiveType.Sphere, body, Vector3.zero, Vector3.one * 2.8f, engineHot);
                Beam(body, Vector3.down * 6, Vector3.up * 6, 0.25f, 0.25f, brass);
                Beam(body, Vector3.left * 4, Vector3.right * 4, 0.24f, 0.24f, brass);
                Shape(PrimitiveType.Cube, body, Vector3.up * 5.8f, Vector3.one * 0.9f, indicator);
                surveyPoints.Add(new SurveyPoint { Body = body, Number = i + 1 });
            }
        }

        void UpdateSurvey(float dt)
        {
            waypoint = null;
            float nearest = float.PositiveInfinity;
            foreach (var point in surveyPoints)
            {
                if (point.Done) continue;
                point.Body.Rotate(0, 28f * dt, 0, Space.Self);
                float distance = (point.Body.position - pilot.position).sqrMagnitude;
                point.Dwell = FlightDynamics.SurveyTime(point.Dwell, dt, distance, velocity.sqrMagnitude);
                if (point.Dwell >= 0.72f)
                {
                    point.Done = true;
                    point.Body.gameObject.SetActive(false);
                    scans++;
                    score = SpaceCampaign.ScoreAfter(score, 37);
                    progress.RecordSurvey(stage, scans);
                    SaveProgress();
                    Notify($"Baliza {point.Number} registrada / +37");
                    PlayCue(pickupCue);
                    continue;
                }
                if (distance < nearest) { waypoint = point; nearest = distance; }
            }
        }

        void DrawSurvey(float right, float top, float unit)
        {
            if (waypoint == null || minimalHud) return;
            Vector3 delta = pilot.InverseTransformPoint(waypoint.Body.position);
            DrawHeading(new Rect(right - 239, top + 115, 222, 20), delta, $"BALIZA {waypoint.Number}", NavigationGold);
            var p = cockpit.WorldToViewportPoint(waypoint.Body.position);
            if (p.z <= 0f || p.x < 0.13f || p.x > 0.87f || p.y < 0.28f || p.y > 0.75f) return;
            float x = p.x * Screen.width / unit, y = (1f - p.y) * Screen.height / unit;
            Outline(new Rect(x - 6, y - 6, 12, 12), NavigationGold);
            if (waypoint.Dwell > 0)
                Meter(new Rect(x - 24, y + 12, 48, 3), waypoint.Dwell * (100f / 0.72f), NavigationGold);
        }
    }
}
