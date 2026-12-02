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

        static readonly string[] Names = {
            "Órbita de Aurora", "Nebulosa de Íon", "Cinturão Caelus", "Anéis de Tétis", "Terra"
        };
        public static SectorMission For(int stage)
        {
            stage = SpaceCampaign.Clamp(stage);
            int zone = SpaceCampaign.Zone(stage);
            string briefing = CampaignStory.Dispatch(stage);
            return new SectorMission(stage == 0 ? "Órbita da Terra" : stage == SpaceCampaign.Last ? "Fronteira silenciosa" : Names[zone],
                briefing, 83147 + stage * 6151, Math.Min(4, SpaceCampaign.Scouts(stage)),
                stage >= 36 ? 3 : stage >= 20 ? 2 : stage >= 9 ? 1 : 0,
                stage == SpaceCampaign.Earth ? 2 : stage % 3,
                zone == 1 ? 0.72f : zone == 2 ? 0.84f : 1f, zone == 1 ? 1.12f : 1f);
        }

        public PatrolRole Role(int slot, bool escort)
        {
            if (escort) return PatrolRole.Guardian;
            return (PatrolRole)((Math.Abs(slot % 3) + CommanderPattern) % 3);
        }
    }
}
