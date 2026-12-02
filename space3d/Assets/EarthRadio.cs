using System;
using System.Collections.Generic;

namespace PrimePro.Space3D
{
    public sealed class EarthRadio
    {
        public string Speaker { get; private set; }
        public string Message { get; private set; }
        public readonly List<string> History = new List<string>();
        readonly string[][] script;
        readonly bool airborne;
        int next;
        float until, collisionAt = -100;
        bool recovered;
        static readonly string[][][] Scripts = {
            new[]{
                new[]{"Lia","Desliguei a conexão externa do módulo. Quem ordenou este bloqueio conhece nossas rotas. Não podemos usar a rede da cidade."},
                new[]{"Noa","As câmeras da avenida caíram uma depois da outra. Não é falta de energia. Estou enviando os módulos de navegação pelo canal de emergência."},
                new[]{"Lia","A credencial usada no ataque veio de dentro da Mersenne. Alguém abriu a porta antes de a frota aparecer."},
                new[]{"Ícaro","Estou na sua retaguarda. O acesso ao Complexo Mersenne está marcado. Não entre no prédio enquanto ainda houver perseguidores no retrovisor."},
                new[]{"Lia","M1 autentica os canais dos hospitais e do resgate. Se perdermos esse núcleo, ninguém saberá em quais ordens confiar."}},
            new[]{
                new[]{"Noa","O acesso principal ao terminal foi bloqueado. Usem a avenida do porto. O servidor de contingência e a equipe do hangar estão esperando vocês."},
                new[]{"Lia","Há veículos sem identificação à frente. Eles não querem recuperar o módulo: querem impedir que ele saia da cidade."},
                new[]{"Ícaro","Perdi contato com os controladores do trânsito. Assumi o canal de emergência. Vou seguir com a escolta e abrir espaço para vocês."},
                new[]{"Noa","Quando chegarem, deixem o veículo na transferência. As chaves seguem com Lia; a telemetria vai para o computador de bordo."},
                new[]{"Lia","Não basta recuperar os servidores. Precisamos descobrir quem ainda tem acesso legítimo a eles."}},
            new[]{
                new[]{"Ícaro","Estou à sua esquerda. São drones de interceptação, não aeronaves civis. Vamos tirá-los da rota de evacuação."},
                new[]{"Lia","As famílias evacuadas dependem deste corredor. Cada drone que passar pode localizar os transportes atrás de nós."},
                new[]{"Noa","O computador calcula a interceptação com a mira ligada. Mantenha os contatos diante do nariz e eu estabilizo o enlace."},
                new[]{"Ícaro","Vou acompanhar seu alvo. Quando você abrir fogo, cubro o mesmo contato. Não vou abandonar sua asa."}},
            new[]{
                new[]{"Lia","Encontrei a assinatura do sinal roubado. Os módulos espalhados neste corredor guardam fragmentos da rota de comando."},
                new[]{"Ícaro","Há interceptadores abaixo das nuvens. Eles estão protegendo alguma coisa além das montanhas."},
                new[]{"Noa","Os fragmentos apontam para cima, não para outra cidade. A estação de origem está em órbita."},
                new[]{"Lia","Então o bloqueio era uma distração. Queriam nos manter no chão enquanto tomavam M1."}},
            new[]{
                new[]{"Ícaro","Os caças de defesa perderam o canal autenticado. Somos a última cobertura do lançamento. Estou com você."},
                new[]{"Noa","A nave está pronta, mas não posso abrir o hangar com esses interceptadores sobre a plataforma."},
                new[]{"Lia","Recuperei uma rota confiável para M1. Só teremos uma janela de lançamento antes de o invasor fechar o enlace."},
                new[]{"Ícaro","Mantenha o ataque. Cada contato que cai dá mais alguns segundos para a equipe no solo."}},
            new[]{
                new[]{"Noa","Separação concluída. Você está no comando da nave. Vou acompanhar propulsão e integridade pelo canal de emergência."},
                new[]{"Ícaro","Estou cobrindo a subida. Minha aeronave não alcança a órbita; em breve você vai seguir sem mim."},
                new[]{"Lia","Os módulos da subida recompõem a autenticação do enlace. Precisamos deles antes de entrar na região de M1."},
                new[]{"Ícaro","Cheguei ao limite operacional. Vou voltar para proteger a base. Nos encontramos quando essa rede voltar a ser nossa."},
                new[]{"Noa","A Terra está atrás de você. À frente está M1. Reconecte o núcleo e descobriremos quantos mundos ainda estão isolados."}}
        };
        public EarthRadio(int stage) { airborne=stage>=2; script=Scripts[Math.Max(0,Math.Min(Scripts.Length-1,stage))]; Advance(0); }
        public void Advance(float now)
        {
            if(now < until || next >= script.Length) return;
            var cue=script[next++]; Publish(cue[0],cue[1],now);
        }
        public void Publish(string speaker,string message,float now)
        {
            Speaker=speaker;Message=message;until=now+Math.Max(9,message.Length/16f);
            History.Add(speaker+": "+message);
            if(History.Count>32) History.RemoveAt(0);
        }
        public void Recovered(float now)
        {
            if(recovered) return; recovered=true;
            Publish("Lia","Recebi o primeiro módulo. A assinatura é válida. Estamos reconstruindo uma rota que o invasor ainda não controla.",now);
        }
        public void Collision(float now)
        {
            if(now-collisionAt<14) return;collisionAt=now;
            Publish("Noa",airborne?"Impacto confirmado. Estabilize a altitude e tire os interceptadores da linha de ataque. Ainda estou recebendo sua telemetria.":"Impacto confirmado. Reduza a potência, procure uma faixa livre e preserve o veículo. Não podemos perder as chaves aqui.",now);
        }
    }
}
