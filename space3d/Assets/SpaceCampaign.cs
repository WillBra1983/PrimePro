using System;

namespace PrimePro.Space3D
{
    public static class SpaceCampaign
    {
        static readonly int[] Numbers = {
            3, 7, 31, 127, 819, 131, 524, 214, 230, 618, 162, 170, 686, 531, 104, 147, 446,
            259, 190, 285, 478, 346, 281, 431, 448, 402, 854, 536, 521, 512, 746, 174, 129,
            412, 814, 623, 127, 437, 924, 125, 299, 122, 315, 124, 202, 169, 316, 581, 300, 467, 148, 881
        };
        public const int Earth = 50, Last = 51, Count = Last + 1;

        public static int Clamp(int stage) => Math.Max(0, Math.Min(Last, stage));
        public static string Label(int stage) => "M" + (Clamp(stage) + 1);
        public static string Prime(int stage)
        {
            stage = Clamp(stage);
            return Numbers[stage] + (stage >= 4 ? "∞" : "");
        }

        public static int Zone(int stage)
        {
            stage = Clamp(stage);
            return stage == 0 || stage == Earth ? 4 : stage % 4;
        }
        public static int Scouts(int stage) => 1 + Clamp(stage) / 9;
        public static int Escorts(int stage) => stage == 0 ? 0 : 1 + Math.Min(3, Clamp(stage) / 13);
        public static int BossHull(int stage) => 110 + Clamp(stage) * 8;
        public static int ScoreAfter(int score, int reward) =>
            (int)Math.Min(int.MaxValue, (long)Math.Max(0, score) + Math.Max(0, reward));

        public static bool IsPrime(int value)
        {
            if (value < 2) return false;
            for (int d = 2; d <= value / d; d++)
                if (value % d == 0) return false;
            return true;
        }
    }

    [Serializable]
    public sealed class CampaignProgress
    {
        public const int Schema = 1;
        public int version = Schema;
        public int unlocked;
        public int selected;
        public int[] best = new int[SpaceCampaign.Count];
        public int[] loadout = new int[SpaceCampaign.Count];
        public int[] parts = new int[SpaceCampaign.Count];
        public int[] reserves = new int[SpaceCampaign.Count];
        public int[] surveys = new int[SpaceCampaign.Count];
        public int[] primeStars = new int[SpaceCampaign.Count];
        public PrimeFlightReport lastPrimeReport;
        public int sensitivity = 70;
        public int sound = 75;
        public bool reduceMotion, optionsSaved, invertControl, inertialFlight, simpleHud;

        public void Validate()
        {
            if (version != Schema) throw new ArgumentException("Unsupported campaign profile.");
            unlocked = SpaceCampaign.Clamp(unlocked);
            selected = Math.Min(unlocked, SpaceCampaign.Clamp(selected));
            Array.Resize(ref best, SpaceCampaign.Count);
            Array.Resize(ref loadout, SpaceCampaign.Count);
            Array.Resize(ref parts, SpaceCampaign.Count);
            Array.Resize(ref reserves, SpaceCampaign.Count);
            Array.Resize(ref surveys, SpaceCampaign.Count);
            Array.Resize(ref primeStars, SpaceCampaign.Count);
            sensitivity = sensitivity <= 0 ? 70 : Math.Max(35, Math.Min(100, sensitivity));
            sound = optionsSaved ? Math.Max(0, Math.Min(100, sound)) : 75;
            for (int i = 0; i < SpaceCampaign.Count; i++)
            {
                best[i] = Math.Max(0, best[i]);
                loadout[i] = Math.Max(0, Math.Min(10, loadout[i]));
                parts[i] = Math.Max(0, Math.Min(8, parts[i]));
                reserves[i] = Math.Max(0, Math.Min(5, reserves[i]));
                primeStars[i]=Math.Max(0,Math.Min(3,primeStars[i]));
                surveys[i] = Math.Max(0, Math.Min(SectorMission.ScansPerSector, surveys[i]));
            }
        }

        public bool Complete(int stage, int points, int weapons, int shipParts = 0, int lives = 0)
        {
            if (stage < 0 || stage > unlocked || stage > SpaceCampaign.Last) return false;
            best[stage] = Math.Max(best[stage], points);
            if (stage < SpaceCampaign.Last)
            {
                unlocked = Math.Max(unlocked, stage + 1);
                loadout[stage + 1] = Math.Max(loadout[stage + 1], Math.Min(10, weapons));
                parts[stage + 1] = Math.Max(parts[stage + 1], Math.Min(8, shipParts));
                reserves[stage + 1] = Math.Max(reserves[stage + 1], Math.Min(5, lives));
            }
            return true;
        }

        public void RecordSurvey(int stage, int scans)
        {
            if (stage < 0 || stage > unlocked) return;
            surveys[stage] = Math.Max(surveys[stage], Math.Min(SectorMission.ScansPerSector, scans));
        }
    }
}
