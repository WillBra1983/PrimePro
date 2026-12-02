using System;

namespace PrimePro.Space3D
{
    // Narrative order is independent of saved mission indexes and vehicle simulation.
    public static class CampaignStory
    {
        public const string Title = "Prime War: Mersenne Security";
        public const string Premise = "Ataques a comunicações na Terra revelam uma guerra pelo controle da rede entre mundos. Você reúne aliados para impedir o isolamento do planeta.";
        public const string Prologue = "O prólogo terrestre tem seis operações: transporte das chaves, fuga para o aeródromo, combate aéreo, recuperação do sinal, defesa do lançamento e ascensão até M1. Abra a Central da campanha para jogar.";
        public const string Security = "Na história, o inimigo rouba chaves e compromete sistemas. Primos não são senhas secretas por si mesmos. M1, M2 e os demais nomes identificam núcleos da rede fictícia.";
        public const string Allies = "Lia • criptografia e comunicações\nÍcaro • piloto de escolta\nNoa • engenharia e recuperação\nÍcaro acompanha as operações aéreas e ajuda a disparar quando você ataca. A cooperação entre jogadores permanece uma etapa futura.";

        public static string Chapter(int stage)
        {
            stage = SpaceCampaign.Clamp(stage);
            return stage == SpaceCampaign.Last ? "Ecos da fronteira" :
                stage == SpaceCampaign.Earth ? "O retorno à Terra" :
                stage < 10 ? "Ruptura orbital" : stage < 24 ? "A rede fragmentada" :
                stage < 38 ? "Mundos aliados" : "A marcha da aliança";
        }

        public static string Contact(int stage)
            => stage < 10 ? "Lia" : stage < 24 ? "Noa" : "Ícaro";

        public static string Dispatch(int stage)
        {
            stage = SpaceCampaign.Clamp(stage);
            if (stage == 0) return "Lia: o núcleo M1 foi atacado. Proteja a órbita da Terra e vença o comandante para abrir nossa rota de defesa.";
            if (stage == SpaceCampaign.Last) return "Lia: a Terra está segura por enquanto. Este sinal pode revelar quem ainda precisa da aliança.";
            if (stage == SpaceCampaign.Earth) return "Lia: a frota chegou à Terra. Proteja o retransmissor e vença o comandante.";
            if (stage < 10) return "Lia: o ataque começou na Terra. Liberte este núcleo para rastrear a origem da invasão.";
            if (stage < 24) return "Noa: cada núcleo reconectado abre uma rota de socorro. Elimine o comando que bloqueia este setor.";
            if (stage < 38) return "Ícaro: há mundos isolados além destas rotas. Vença o comandante para abrir caminho à aliança.";
            return "Ícaro: o inimigo avança sobre a Terra. Rompa este bloqueio antes do confronto final.";
        }
    }
}
