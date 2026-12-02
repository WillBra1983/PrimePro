using System;

namespace PrimePro.Space3D
{
    public enum EarthVehicle { Car, Aircraft, Fighter, Shuttle }

    public sealed class EarthOperation
    {
        public readonly string Title, Location, Briefing, Radio, Debrief;
        public readonly EarthVehicle Vehicle;
        public readonly float Distance, Cruise;
        public readonly int DataNeeded, KillsNeeded;
        public EarthOperation(string title, string location, EarthVehicle vehicle, float distance, float cruise,
            int data, int kills, string briefing, string radio, string debrief)
        {
            Title = title; Location = location; Vehicle = vehicle; Distance = distance; Cruise = cruise;
            DataNeeded = data; KillsNeeded = kills; Briefing = briefing; Radio = radio; Debrief = debrief;
        }
    }

    public static class EarthCampaign
    {
        public const int Count = 6;
        static readonly EarthOperation[] Operations = {
            new EarthOperation("Chaves em trânsito", "Terra • centro financeiro", EarthVehicle.Car, 1800, 32, 0, 0,
                "Leve Lia ao Complexo Mersenne. Segure o acelerador, freie para negociar o tráfego e abra distância dos perseguidores. Ícaro e Noa darão cobertura. Despiste o ataque, siga as placas verdes, entre no pátio à direita e freie na vaga da recepção.",
                "Lia: são chaves de recuperação, não números secretos. Sem elas, perderemos as comunicações.",
                "A equipe entrou no Complexo Mersenne. Uma credencial interna foi usada para atacar M1. Noa identifica uma rota de transferência para o terminal portuário."),
            new EarthOperation("A ponte de saída", "Terra • distrito portuário", EarthVehicle.Car, 2400, 38, 0, 0,
                "Saia do centro em direção ao terminal seguro. Há uma nova equipe inimiga na rota. Use velocidade e frenagem, peça cobertura e perca a perseguição. Pare na área de recepção; a equipe vai preparar a saída aérea dentro do terminal.",
                "Noa: preparei um avião de ligação. Traga o veículo até a pista; precisamos sair antes do bloqueio aéreo.",
                "A equipe chegou ao terminal seguro. Os inimigos monitoram as vias terrestres. Ícaro propõe uma evacuação aérea pelo litoral."),
            new EarthOperation("Corredor de evacuação", "Terra • litoral e nuvens", EarthVehicle.Aircraft, 4800, 82, 0, 2,
                "Ícaro acompanha seu avião. Ative a mira e o canhão para interceptar dois drones. Cruze o corredor aéreo e mantenha a integridade da aeronave.",
                "Ícaro: estou na sua asa. Se estivermos alinhados, posso ajudar a atingir os drones. Você comanda o ataque.",
                "O corredor está livre. A telemetria dos drones aponta para uma estação de comando nas montanhas."),
            new EarthOperation("O sinal sequestrado", "Terra • cadeia de montanhas", EarthVehicle.Aircraft, 5600, 90, 2, 3,
                "Recupere dois módulos de telemetria e intercepte três drones para localizar a origem do sinal. Não deixe o inimigo cortar a rota de comunicação.",
                "Lia: o invasor está usando credenciais roubadas. Cada módulo recuperado revela uma parte da rota de ataque.",
                "O sinal vem da órbita. O inimigo prepara um ataque ao lançamento da nossa nave de defesa."),
            new EarthOperation("Última defesa", "Terra • perímetro de lançamento", EarthVehicle.Fighter, 7600, 128, 0, 4,
                "Assuma o caça e derrube quatro interceptadores. Ícaro dará cobertura. Complete a patrulha para liberar o lançamento da nave orbital.",
                "Ícaro: eles estão descendo sobre a base. Vamos abrir uma passagem para a nave de Noa.",
                "A base foi defendida. Noa concluiu a nave e transferiu as chaves para um módulo protegido."),
            new EarthOperation("Ruptura orbital", "Terra • subida para a órbita", EarthVehicle.Shuttle, 10000, 162, 2, 3,
                "Pilote a nave de ascensão. Recupere dois módulos e destrua três drones durante a subida. Ao concluir, a campanha continua no núcleo M1, na órbita da Terra.",
                "Noa: propulsão pronta. Lia está conectada e Ícaro acompanha a subida. Agora precisamos alcançar o núcleo M1.",
                "Você deixou a atmosfera. A batalha pelo núcleo M1 começa agora. A Terra depende da rede que vamos reconstruir.")
        };
        public static EarthOperation For(int index) => Operations[Math.Max(0, Math.Min(Count - 1, index))];
    }

    [Serializable]
    public sealed class EarthProgress
    {
        public int version = 1, unlocked, selected;
        public bool completed;
        public int[] best = new int[EarthCampaign.Count];
        public void Validate()
        {
            if (version != 1) throw new ArgumentException("Unsupported Earth profile");
            unlocked = Math.Max(0, Math.Min(EarthCampaign.Count - 1, unlocked));
            selected = Math.Max(0, Math.Min(unlocked, selected));
            Array.Resize(ref best, EarthCampaign.Count);
            for (int i = 0; i < best.Length; i++) best[i] = Math.Max(0, best[i]);
        }
        public bool Complete(int stage, int score)
        {
            if (stage < 0 || stage >= EarthCampaign.Count || stage > unlocked) return false;
            best[stage] = Math.Max(best[stage], Math.Max(0, score));
            unlocked = Math.Max(unlocked, Math.Min(EarthCampaign.Count - 1, stage + 1));
            if (stage == EarthCampaign.Count - 1) completed = true;
            return true;
        }
    }

    public static class EarthRoad
    {
        public static bool FrontContact(float relativeX,float previousZ,float nextZ)
            => Math.Abs(relativeX) < 1.98f && previousZ >= 4.55f && nextZ <= 4.7f;
        public static bool RearContact(float relativeX,float previousZ,float nextZ)
            => Math.Abs(relativeX) < 1.98f && previousZ <= -4.55f && nextZ >= -4.7f;
        public static bool SweepsSide(float fromX,float toX,float obstacleX,float clearance)
            => (toX-fromX)*(obstacleX-fromX) > 0 &&
               Math.Max(fromX,toX) > obstacleX-clearance && Math.Min(fromX,toX) < obstacleX+clearance;
    }

    // Simulation state also runs without the Unity runtime for verification.
    public sealed class EarthRun
    {
        public readonly EarthOperation Operation;
        public float Distance, Time, Hull = 100, Speed;
        public int Data, Kills, Score;
        public float ParkTime;
        public RoadFrame Road => EarthReturn.Sample(Distance,Operation.Distance);
        public float ArrivalRemaining => Road.Approach?Operation.Distance-Road.Z:float.PositiveInfinity;
        public bool Ended, Won;
        public EarthRun(EarthOperation operation) { Operation = operation; Speed = operation.Vehicle==EarthVehicle.Car?0:operation.Cruise; }
        public void Advance(float seconds, float throttle, float speedLimit = float.PositiveInfinity, float brake = 0, float steer = 0)
        {
            if (Ended || seconds <= 0 || float.IsNaN(seconds) || float.IsInfinity(seconds)) return;
            throttle = Math.Max(0, Math.Min(1, throttle));
            float wanted = Operation.Cruise * (Operation.Vehicle == EarthVehicle.Car ? throttle * 1.3f : .55f + throttle * .65f);
            if(Operation.Vehicle==EarthVehicle.Car)
                Speed=EarthDriving.Step(Speed,throttle,brake,steer,Operation.Cruise*1.55f,seconds);
            else Speed += (wanted - Speed) * (float)(1 - Math.Exp(-seconds * 2));
            if(Operation.Vehicle==EarthVehicle.Car) speedLimit=Math.Min(speedLimit,Road.Limit);
            Speed = Math.Min(Speed, Math.Max(0, speedLimit));
            Time += seconds; Distance += Speed * seconds;
            if (Operation.Vehicle==EarthVehicle.Car)
            {
                return;
            }
            if (Distance >= Operation.Distance)
            {
                Ended = true;
                Won = Hull > 0 && Data >= Operation.DataNeeded && Kills >= Operation.KillsNeeded;
                if (Won) Score = SpaceCampaign.ScoreAfter(Score, (int)Hull * 3);
            }
        }
        public void TryDock(float lateral,bool braking,bool clear,float seconds)
        {
            if(Ended||Operation.Vehicle!=EarthVehicle.Car||seconds<=0||float.IsNaN(seconds)||float.IsInfinity(seconds)) return;
            bool inside=EarthAccess.Parked(lateral,ArrivalRemaining);
            ParkTime=inside&&braking&&Speed<1.4f&&clear?ParkTime+seconds:0;
            if(ParkTime<1.2f) return;
            Ended=Won=true;Score=SpaceCampaign.ScoreAfter(Score,(int)Hull*3);
        }
        public void Damage(float amount)
        {
            if (Ended) return;
            Hull = Math.Max(0, Hull - Math.Max(0, amount));
            if (Hull <= 0) { Ended = true; Won = false; }
        }
        public void Recover() { if (!Ended) { Data++; Score = SpaceCampaign.ScoreAfter(Score, 31); Hull = Math.Min(100, Hull + 5); } }
        public void Defeat() { if (!Ended) { Kills++; Score = SpaceCampaign.ScoreAfter(Score, 127); } }
    }
}
