namespace PrimePro.Space3D
{
    public sealed class StoryBeat
    {
        public readonly string Speaker,Text;
        public StoryBeat(string speaker,string text){Speaker=speaker;Text=text;}
    }
    public static class EarthStory
    {
        public static StoryBeat[] Scene(int stage,bool aftermath)
        {
            if(!aftermath)
            {
                if(stage==0) return new[]{
                    new StoryBeat("LIA","O centro Mersenne acabou de revogar nossas credenciais. Alguém está usando a nossa rede para nos transformar em intrusos na própria cidade."),
                    new StoryBeat("NOA","Enviei dois veículos de escolta. Segure o acelerador para ganhar distância e use o freio quando o trânsito fechar. Não entregue o módulo a ninguém na rua."),
                    new StoryBeat("NOA","Três ultrapassagens próximas sem tocar nos carros ativam quatro segundos de proteção contra disparos e liberam outra cobertura. O indicador âmbar acende no painel."),
                    new StoryBeat("ÍCARO","Vou proteger sua retaguarda. Se o ataque apertar, peça cobertura. Primeiro perdemos a perseguição. Siga as placas verdes do Complexo Mersenne, saia à direita e freie na vaga da recepção, dentro do pátio. Se passar, siga as placas de retorno.")};
                if(stage==1) return new[]{
                    new StoryBeat("LIA","A assinatura que encontramos dentro do complexo é autêntica. O invasor não arrombou a rede: alguém deu a ele uma chave válida."),
                    new StoryBeat("NOA","O servidor de contingência está no terminal portuário. Temos de chegar lá antes que a credencial seja usada para localizar as equipes de evacuação."),
                    new StoryBeat("ÍCARO","Há outra equipe esperando por nós no centro. Minha escolta vai contra-atacar. Despiste os perseguidores e freie na recepção do terminal; entraremos juntos.")};
                if(stage==2) return new[]{new StoryBeat("NOA","As vias terrestres estão comprometidas. Preparei um avião de ligação para levar o módulo até o corredor de evacuação."),new StoryBeat("ÍCARO","Vou na sua asa. Mantenha os drones à frente e ative a mira e os disparos. Quando você atacar, acompanho seu alvo."),new StoryBeat("LIA","Nos transportes atrás de nós estão as equipes que podem reconstruir a rede. Não podemos deixar que o inimigo as encontre.")};
                if(stage==3) return new[]{new StoryBeat("LIA","Os drones receberam ordens de um retransmissor acima das montanhas. Preciso dos fragmentos de telemetria para localizar a estação de origem."),new StoryBeat("NOA","Recupere dois módulos e intercepte três drones. Vou montar o mapa enquanto vocês mantêm o corredor aberto.")};
                if(stage==4) return new[]{new StoryBeat("NOA","A origem do sinal está em órbita. A nave de ascensão está pronta, mas o inimigo encontrou nossa plataforma de lançamento."),new StoryBeat("ÍCARO","Assuma o caça. Vamos impedir que quatro interceptadores alcancem a base. Essa é a única janela que temos para chegar a M1.")};
                return new[]{new StoryBeat("NOA","Separação concluída. Agora é uma nave, não um avião. A subida vai levar você até a região do núcleo M1."),new StoryBeat("ÍCARO","Acompanho a primeira parte da ascensão. Depois preciso voltar para proteger a base. Faça essa viagem valer a pena."),new StoryBeat("LIA","Recupere os módulos do enlace e vença os drones. Se reconectarmos M1, saberemos quantos mundos ainda conseguem ouvir a Terra.")};
            }
            if(stage==0) return new[]{new StoryBeat("NOA","Portas fechadas. Desativei o enlace externo do prédio. Pela primeira vez desde o ataque, temos uma sala em que podemos conversar sem sermos rastreados."),new StoryBeat("LIA","A credencial usada no bloqueio pertence à equipe que mantém o núcleo M1. Isso explica por que os sistemas aceitaram as ordens do invasor."),new StoryBeat("ÍCARO","Então não estamos fugindo de uma patrulha. Estamos protegendo a prova de que a rede foi tomada por dentro."),new StoryBeat("NOA","O próximo passo é o terminal portuário. Lá há um servidor fora da rede principal. Vamos copiar a prova, preparar uma saída aérea e descobrir quem assinou essa ordem.")};
            if(stage==1) return new[]{new StoryBeat("LIA","A cópia está segura no servidor de contingência. Mesmo que tomem o módulo, não poderão apagar o que encontramos."),new StoryBeat("NOA","O mapa mostra interceptadores em todas as saídas terrestres. Preparei um avião de ligação no hangar do terminal."),new StoryBeat("ÍCARO","Vou sair primeiro e marcar um corredor pelo litoral. Na próxima operação, você pilota. Eu cuido da sua asa."),new StoryBeat("LIA","A missão mudou. Agora precisamos proteger a evacuação e alcançar a origem do sinal antes que M1 silencie a Terra.")};
            return new[]{new StoryBeat("LIA",EarthCampaign.For(stage).Debrief),new StoryBeat("NOA",stage==5?"O núcleo M1 está à frente. A próxima batalha decidirá se conseguiremos reconstruir uma rota de confiança para a Terra.":"Recebi os dados da operação. Vou preparar o veículo e a rota do próximo trecho. Você terá o briefing antes de partir.")};
        }
    }
}
