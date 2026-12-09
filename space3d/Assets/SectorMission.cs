using System;

namespace PrimePro.Space3D
{
    public enum PatrolRole { Pursuer, Interceptor, Guardian }

    public sealed class SectorMission
    {
        public const int ScansPerSector = 3;
        public readonly string Name, Briefing;
        public readonly int StarSeed, InitialPatrols, Reinforcements, CommanderPattern;
        public readonly float Visibility, ScoutPace;

        SectorMission(string name, string briefing, int seed, int patrols, int reinforcements, int pattern,
            float visibility, float scoutPace)
        {
            Name = name;
            Briefing = briefing;
            StarSeed = seed;
            InitialPatrols = patrols;
            Reinforcements = reinforcements;
            CommanderPattern = pattern;
            Visibility = visibility;
            ScoutPace = scoutPace;
        }

        public int Landscape => Stage == 0 || Stage == SpaceCampaign.Earth ? 2 : Stage==SpaceCampaign.Last?4:(Stage-1)%6;
        public int Stage { get; private set; }
        public float RouteLength => 6000f + (Stage%5)*900f;
        public bool RequiresSurvey => Landscape==1||Landscape==4;
        public bool EscortFlight => Landscape==0;
        public string Contract => EscortFlight?"Escolte o transporte":RequiresSurvey?"Reconheça três balizas":"Intercepte o comandante";
        public string LandscapeName => new[]{"Costa da Terra","Cordilheira terrestre","Órbita da Terra","Corredor de destroços","Fronteira de Íon","Anéis de Tétis"}[Landscape];
        public static SectorMission For(int stage)
        {
            stage = SpaceCampaign.Clamp(stage);
            int zone = SpaceCampaign.Zone(stage);
            string briefing = CampaignStory.Dispatch(stage);
            var result = new SectorMission(stage == 0 ? "Órbita da Terra" : "Missão "+(stage+1),
                briefing, 83147 + stage * 6151, Math.Min(4, 2+SpaceCampaign.Scouts(stage)),
                stage >= 30 ? 3 : 2,
                stage == SpaceCampaign.Earth ? 2 : stage % 3,
                zone == 1 ? 0.72f : zone == 2 ? 0.84f : 1f, zone == 1 ? 1.12f : 1f);
            result.Stage=stage;
            return result;
        }

        public PatrolRole Role(int slot, bool escort)
        {
            if (escort) return PatrolRole.Guardian;
            return (PatrolRole)((Math.Abs(slot % 3) + CommanderPattern) % 3);
        }
    }
}
