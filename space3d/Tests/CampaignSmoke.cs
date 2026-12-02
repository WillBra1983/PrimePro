using System;
using PrimePro.Space3D;

static class CampaignSmoke
{
    static void Require(bool valid, string check)
    {
        if (!valid) throw new Exception(check);
    }

    static void Main()
    {
        Require(!FlightDynamics.ValidGravity(0) && !FlightDynamics.ValidGravity(float.NaN) &&
            !FlightDynamics.ValidGravity(float.PositiveInfinity) && !FlightDynamics.ValidGravity(.249f) &&
            FlightDynamics.ValidGravity(.25f) && FlightDynamics.ValidGravity(1f), "sensor validity and fallback boundary");
        Require(CampaignStory.Chapter(SpaceCampaign.Earth) == "O retorno à Terra" &&
            CampaignStory.Chapter(SpaceCampaign.Last) == "Ecos da fronteira", "story finale and epilogue");
        for (int stage = 0; stage < SpaceCampaign.Count; stage++)
            Require(!string.IsNullOrEmpty(CampaignStory.Chapter(stage)) &&
                SectorMission.For(stage).Briefing == CampaignStory.Dispatch(stage), "story briefing " + stage);
        Require(CampaignStory.Chapter(-1) == CampaignStory.Chapter(0) &&
            CampaignStory.Chapter(100) == CampaignStory.Chapter(SpaceCampaign.Last), "story boundaries");
        EarthSmoke.Run();
        VerifyWeaponsAndRadar();
        VerifyMissions();
        VerifyOrbitAndObstacles();
        Require(FlightDynamics.ShouldBreakPass(5f, 0f, 44f, false, false), "fighter commits to a close pass");
        Require(!FlightDynamics.ShouldBreakPass(4f, 0f, 25f, false, true) &&
            !FlightDynamics.ShouldBreakPass(7f, 8f, 24f, false, false), "no reversal during break or re-entry window");
        Require(FlightDynamics.ShouldBreakPass(8f, 8f, 60f, true, false) &&
            !FlightDynamics.ShouldBreakPass(8f, 8f, 60f, false, false), "commander leaves more room to turn");
        Require(FlightDynamics.Axis(2.9f) == 0 && FlightDynamics.Axis(30f) == 1 &&
            FlightDynamics.Axis(-18f) < 0, "neutral and steering response");
        Require(FlightDynamics.TryTravelTime(-6400, 0, 10000, out var t) && Math.Abs(t - 1.25f) < 0.0001f,
            "lateral interception time");
        Require(FlightDynamics.TryTravelTime(0, -20000, 10000, out t) && Math.Abs(t - 0.5f) < 0.0001f,
            "linear interception time");
        Require(!FlightDynamics.TryTravelTime(404, 20400, 10000, out _), "faster retreating target");
        Require(!FlightDynamics.TryTravelTime(400, 0, 3000, out _), "unreachable lateral target");
        var campaign = new CampaignProgress();
        Require(!campaign.Complete(3, 900, 2), "locked mission");
        Require(campaign.Complete(0, 12, 2, 1, 2), "boss victory without a minimum score");
        Require(campaign.unlocked == 1 && campaign.best[0] == 12 && campaign.loadout[1] == 2 &&
            campaign.parts[1] == 1 && campaign.reserves[1] == 2, "advance and retain inventory");
        Require(campaign.Complete(0, 8, 1), "replay");
        Require(campaign.best[0] == 12 && campaign.loadout[1] == 2, "replay cannot downgrade progress");
        for (int i = 1; i < SpaceCampaign.Count; i++)
            Require(campaign.Complete(i, i, 3), "advance to " + SpaceCampaign.Label(i));
        Require(campaign.unlocked == SpaceCampaign.Last, "terminal mission");
        Require(SpaceCampaign.Prime(3) == "127" && SpaceCampaign.Prime(4) == "819\u221e" &&
                SpaceCampaign.Prime(SpaceCampaign.Last) == "881\u221e", "prefix display");
        Require(SpaceCampaign.Zone(SpaceCampaign.Earth) == 4, "Earth finale");
        Require(SpaceCampaign.Zone(0) == 4 && SectorMission.For(0).Name == "Órbita da Terra",
            "M1 starts at Earth in both environment and title");
        Require(SpaceCampaign.Zone(1) == 1 && SpaceCampaign.Label(0) == "M1",
            "Earth opening preserves subsequent sector and mission identifiers");
        Require(SpaceCampaign.Scouts(0) < SpaceCampaign.Scouts(35) &&
                SpaceCampaign.Escorts(0) < SpaceCampaign.Escorts(35) &&
                SpaceCampaign.BossHull(0) < SpaceCampaign.BossHull(35), "difficulty progression");
        Require(!SpaceCampaign.IsPrime(-7) && !SpaceCampaign.IsPrime(1) && SpaceCampaign.IsPrime(2) &&
                SpaceCampaign.IsPrime(1009) && !SpaceCampaign.IsPrime(10201), "prime-only cargo");
        Require(SpaceCampaign.ScoreAfter(int.MaxValue - 1, 1009) == int.MaxValue, "saturating score");
        campaign.selected = 900;
        campaign.best = new[] {-70};
        campaign.loadout = null;
        campaign.Validate();
        Require(campaign.selected == SpaceCampaign.Last && campaign.best[0] == 0 &&
                campaign.best.Length == SpaceCampaign.Count && campaign.loadout.Length == SpaceCampaign.Count, "profile validation");
        campaign.version++;
        try { campaign.Validate(); }
        catch (ArgumentException) { Console.WriteLine("Space campaign, aiming, automatic fire and radar checks passed."); return; }
        throw new Exception("unsupported profile version");
    }

    static void VerifyOrbitAndObstacles()
    {
        Require(FlightDynamics.HeadingError(0, 0, 95) == 0, "zero on target");
        Require(FlightDynamics.HeadingError(0, 0, -95) == 180, "half turn for a target directly behind");
        Require(Math.Abs(FlightDynamics.HeadingError(1, 0, 1) - 45f) < 0.001f, "45 degree lateral correction");
        Require(Math.Abs(FlightDynamics.HeadingError(1, 1, 1) - 54.73561f) < 0.001f, "combined yaw and pitch");
        Require(FlightDynamics.BearingRotation(-20, 0) == -90 && FlightDynamics.BearingRotation(20, 0) == 90,
            "direction arrow follows the sign of lateral displacement");
        Require(FlightDynamics.BearingRotation(0, 20) == 0 && FlightDynamics.BearingRotation(0, -20) == 180,
            "direction arrow shows an altitude correction");
        Require(FlightDynamics.TrailDistance(11, true) > FlightDynamics.TrailDistance(3, false), "commanders require a larger gap");
        Require(FlightDynamics.ObstacleIntegrity(4, false) < FlightDynamics.ObstacleIntegrity(12, false)
            && FlightDynamics.ObstacleIntegrity(12, true) == 12, "size and debris affect integrity");
        Require(!FlightDynamics.OrbitCaptured(330, 330, 48) && !FlightDynamics.OrbitCaptured(330, 330, 0, 20),
            "plane error prevents orbit capture");

        const float step = 0.02f, desiredRadius = 330f;
        double x = 1050, y = 0, u = 42, v = 0, angle = 0;
        bool captured = false;
        for (int i = 0; i < 3600; i++)
        {
            float r = (float)Math.Sqrt(x*x + y*y);
            double radial = FlightDynamics.OrbitRadialSpeed(desiredRadius, r);
            double tangent = FlightDynamics.OrbitTangentSpeed(desiredRadius, r, 0);
            double desiredX = (x * radial - y * tangent) / r, desiredY = (y * radial + x * tangent) / r;
            double cap = Math.Min(1, 76 / Math.Max(0.01, Math.Sqrt(desiredX*desiredX + desiredY*desiredY)));
            double dx = desiredX * cap - u, dy = desiredY * cap - v;
            double response = Math.Min(1, (42 * step) / Math.Max(0.01, Math.Sqrt(dx*dx + dy*dy)));
            u += dx * response;
            v += dy * response;
            double nextX = x + u * step, nextY = y + v * step;
            if (FlightDynamics.OrbitCaptured(desiredRadius, r, 0))
            {
                captured = true;
                angle += Math.Atan2(x * nextY - y * nextX, x * nextX + y * nextY);
            }
            Require(Math.Sqrt(nextX*nextX + nextY*nextY) > 225 + 70, "orbit path stays above surface");
            x = nextX;
            y = nextY;
        }
        Require(captured && angle >= Math.PI * 2, "the simulated ship reaches orbit and completes a full lap");

        float pilotZ = 0f, contactZ = 360f, speed = -35f, targetSpeed = 92f;
        for (int i = 0; i < 1500; i++)
        {
            float separation = contactZ - pilotZ;
            float follow = separation + targetSpeed * FlightDynamics.PursuitLookAhead(Math.Abs(separation))
                - FlightDynamics.TrailDistance(3f, false);
            float closing = Math.Sign(follow) * FlightDynamics.PursuitClosingSpeed(Math.Abs(follow));
            float desired = Math.Max(-129f, Math.Min(129f, closing + targetSpeed));
            speed += Math.Max(-57f * step, Math.Min(57f * step, desired - speed));
            pilotZ += speed * step;
            contactZ += targetSpeed * step;
            Require(pilotZ < contactZ - 4f, "pursuit keeps the pilot out of a fleeing fighter's hull");
        }
        Require(contactZ - pilotZ < 45f, "pursuit catches a retreating fighter instead of waiting for it");
    }

    static void VerifyMissions()
    {
        var profile = new CampaignProgress();
        Require(SectorMission.For(0).Reinforcements == 0, "first mission has no second wave");
        Require(SectorMission.For(40).Reinforcements >= 2 && SectorMission.For(40).InitialPatrols >= 3,
            "late missions have additional waves");
        Require(SectorMission.For(0).Name != SectorMission.For(1).Name, "different environments");
        Require(SectorMission.For(SpaceCampaign.Earth).CommanderPattern == 2, "Earth commander");
        Require(SectorMission.For(1).Role(0, true) == PatrolRole.Guardian &&
            SectorMission.For(0).Role(0, false) != SectorMission.For(0).Role(1, false), "patrol roles");
        profile.RecordSurvey(40, 3);
        Require(profile.surveys[40] == 0, "cannot survey a locked mission");
        profile.RecordSurvey(0, 2);
        profile.RecordSurvey(0, 1);
        Require(profile.surveys[0] == 2 && profile.unlocked == 0, "survey record never gates or unlocks a mission");
        profile.surveys = null;
        profile.sound = 0;
        profile.sensitivity = 0;
        profile.Validate();
        Require(profile.surveys.Length == SpaceCampaign.Count && profile.sound == 75 && profile.sensitivity == 70,
            "profile remains compatible with earlier saves");
        profile.optionsSaved = true;
        profile.sound = 0;
        profile.Validate();
        Require(profile.sound == 0, "saved mute survives reload");
        float dwell = 0;
        for (int i = 0; i < 40; i++) dwell = FlightDynamics.SurveyTime(dwell, 0.02f, 22 * 22, 42 * 42);
        Require(dwell == 0.72f, "survey completes while nearby");
        Require(FlightDynamics.SurveyTime(dwell, 0.1f, 27 * 27, 42 * 42) < dwell, "range breaks survey");
        Require(FlightDynamics.SurveyTime(dwell, 0.1f, 20 * 20, 72 * 72) < dwell, "excess speed breaks survey");
        float energy = 100;
        Require(FlightDynamics.SpendPulse(ref energy, 0) && energy == 64, "pulse consumes energy");
        Require(!FlightDynamics.SpendPulse(ref energy, 0.6f) && energy == 64, "pulse cooldown prevents a second draw");
        energy = 35;
        Require(!FlightDynamics.SpendPulse(ref energy, 0) && energy == 35, "insufficient energy prevents pulse");
    }

    static void VerifyWeaponsAndRadar()
    {
        var cannon = new FlightWeapons();
        Require(!cannon.Advance(0.02f, false, 0), "auto fire starts disabled");
        Require(cannon.Advance(0.02f, true, 0), "manual fire works independently");
        cannon.ToggleAuto();
        cannon.Reset();
        int shots = 0;
        for (int i = 0; i < 500; i++)
            if (cannon.Advance(0.02f, false, 0)) shots++;
        Require(shots >= 44 && shots <= 52 && !cannon.Cooling, "steady auto fire without target or manual input");
        cannon.Reset();
        bool paused = false, resumed = false;
        for (int i = 0; i < 1200; i++)
        {
            bool wasCooling = cannon.Cooling;
            bool shot = cannon.Advance(0.02f, false, 10);
            if (cannon.Cooling && wasCooling) { paused = true; Require(!shot, "no shots while cooling"); }
            if (paused && shot && !cannon.Cooling) resumed = true;
        }
        Require(paused && resumed && cannon.Auto, "auto fire resumes after cooling");
        cannon.ToggleAuto();
        for (int i = 0; i < 100; i++)
            Require(!cannon.Advance(0.02f, false, 0), "toggle off stops auto fire");

        Require(FlightDynamics.TargetSide(30, 10, 140) == RadarSide.Front, "ahead to the right");
        Require(FlightDynamics.TargetSide(-30, -10, -140) == RadarSide.Rear, "behind to the left");
        Require(FlightDynamics.TargetSide(0, 0, -1) == RadarSide.Rear, "directly behind");
        Require(FlightDynamics.TargetSide(-140, 0, 5) == RadarSide.Left, "left at the horizon");
        Require(FlightDynamics.TargetSide(140, 0, -5) == RadarSide.Right, "right at the horizon");
        Require(FlightDynamics.TargetSide(0, 140, 5) == RadarSide.Above, "near vertical above");
        Require(FlightDynamics.TargetSide(0, -140, -5) == RadarSide.Below, "near vertical below");
    }
}
