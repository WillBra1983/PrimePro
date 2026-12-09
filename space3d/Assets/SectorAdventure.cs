using System.Collections.Generic;
using UnityEngine;

namespace PrimePro.Space3D
{
    public sealed partial class SectorFlight
    {
        sealed class Celestial {public string Name;public Transform Body;public float Radius;public Collider Collider;}
        readonly List<Celestial> celestialBodies=new List<Celestial>(3);
        int destination,celestialImpacts,destroyedHazards;
        bool approachBody;
        float lastDamageTime,shieldRecovery;
        Material distantWorldPaint;
        Celestial Destination => celestialBodies.Count==0?null:celestialBodies[Mathf.Clamp(destination,0,celestialBodies.Count-1)];
        float SurfaceDistance(Celestial body)=>Mathf.Max(0,Vector3.Distance(pilot.position,body.Body.position)-body.Radius);
        void ResetAdventure(){celestialBodies.Clear();destination=celestialImpacts=destroyedHazards=0;approachBody=false;shieldRecovery=0;}
        void AddCelestial(string title,Transform body,float radius)
        {
            var collider=body.GetComponent<SphereCollider>();collider.enabled=true;collider.radius=.5f;body.gameObject.layer=8;
            celestialBodies.Add(new Celestial{Name=title.StartsWith("Terra")?"Terra":title,Body=body,Radius=radius,Collider=collider});
        }
        bool IsCelestial(Collider collider){foreach(var body in celestialBodies)if(body.Collider==collider)return true;return false;}
        void BuildSecondWorld()
        {
            if(!distantWorldPaint)distantWorldPaint=Paint(.64f,.29f,.14f);
            distantWorldPaint.SetFloat("_Planet",1);distantWorldPaint.SetFloat("_Grain",.25f);distantWorldPaint.SetFloat("_Rim",.3f);
            var other=Shape(PrimitiveType.Sphere,sector,new Vector3(1100,-180,3300),Vector3.one*780,distantWorldPaint,8);
            other.name="Ares / mundo rochoso";other.GetComponent<MeshFilter>().sharedMesh=PlanetGeometry();
            AddCelestial("Ares",other.transform,390);
        }
        void NextDestination()
        {
            if(celestialBodies.Count==0){Notify("Navegação terrestre: siga a rota");return;}
            destination=(destination+1)%celestialBodies.Count;approachBody=false;
            Notify("Destino: "+Destination.Name);
        }
        void ToggleApproach()
        {
            if(!InFlight||Destination==null)return;
            if(approachBody){approachBody=false;Notify("Pilotagem manual");return;}
            ReleaseOrbit();ReleasePursuit();routePilot=false;approachBody=true;steer=Vector2.zero;
            Notify("Aproximação de "+Destination.Name+" • mover ou frear cancela");
        }
        Vector3 GuideCelestial(float dt)
        {
            if(Destination==null){approachBody=false;return Vector3.zero;}
            Vector3 delta=Destination.Body.position-pilot.position;
            if(delta.sqrMagnitude>1)pilot.rotation=Quaternion.RotateTowards(pilot.rotation,Quaternion.LookRotation(delta.normalized,pilot.up),65*dt);
            float speed=Mathf.Clamp((delta.magnitude-Destination.Radius-85)*.7f,0,160);
            return delta.normalized*speed;
        }
        void BuildFlightHazards(System.Random random)
        {
            for(int i=0;i<36;i++)
            {
                float z=270+i*mission.RouteLength/37;
                float side=i%2==0?-1:1;
                Vector3 p=JourneyLocal(z)+new Vector3(side*(14+(float)random.NextDouble()*65),-18+(float)random.NextDouble()*48,0);
                float size=7+(float)random.NextDouble()*12;
                var rock=Shape(PrimitiveType.Sphere,journeyRoot,p,new Vector3(size,size*.8f,size),dust,8);
                rock.name="Destroço destrutível / corredor";SculptRock(rock,i%stones.Length);RegisterObstacle(rock,size,false,Vector3.zero);
            }
        }
        Vector3 AvoidFlightObstacle(Vector3 desired)
        {
            if(desired.sqrMagnitude<1)return desired;
            if(!Physics.SphereCast(pilot.position,5,desired.normalized,out var hit,Mathf.Max(38,velocity.magnitude*.8f),ObstacleMask,QueryTriggerInteraction.Ignore))return desired;
            Vector3 tangent=Vector3.ProjectOnPlane(desired,hit.normal);
            if(tangent.sqrMagnitude<100)tangent=Vector3.ProjectOnPlane(pilot.right,hit.normal)*65;
            return Vector3.ClampMagnitude(tangent+hit.normal*55,95);
        }
        void StepAdventure(float dt)
        {
            StepPrimeSignals();
            if(elapsed-lastDamageTime>5&&shield<60)
            {
                shieldRecovery+=dt*8;
                int restore=Mathf.FloorToInt(shieldRecovery);shield=Mathf.Min(60,shield+restore);shieldRecovery-=restore;
            }
        }
        string CurrentFlightObjective()
        {
            if(commanderDefeated&&!PrimeGoalReady)return "4 / 4 • Recupere os núcleos primos para sair";
            if(commanderDefeated)return "4 / 4 • Alcance a rota de saída";
            if(bossDeployed)return Shielded(boss)?"3 / 4 • Elimine as escoltas do comandante":"3 / 4 • Destrua o comandante";
            if(opponents.Count==0)return reinforcementCount<mission.Reinforcements?"2 / 4 • Avance até o próximo confronto":"3 / 4 • Rastreie o comandante";
            return reinforcementCount==0?"1 / 4 • Intercepte os batedores":"2 / 4 • Elimine os reforços • "+reinforcementCount+" / "+mission.Reinforcements;
        }
        void DrawFlightPad(float unit)
        {
            if(radarGlass==null)radarGlass=MakeRadarGlass();
            float radius=Screen.height*.14f/unit;
            Vector2 center=new Vector2(Screen.width*.16f/unit,Screen.height*.76f/unit);
            Color old=GUI.color;GUI.color=new Color(1,1,1,.55f);
            GUI.DrawTexture(new Rect(center.x-radius,center.y-radius,radius*2,radius*2),radarGlass);GUI.color=old;
            GUI.Label(new Rect(center.x-35,center.y-radius-20,70,18),"VOO",centered);
            Vector2 point=center+new Vector2(steer.x,-steer.y)*radius*.7f;
            Outline(new Rect(point.x-6,point.y-6,12,12),Signal);
        }
        void DrawDestinations(float x,float y,float unit)
        {
            if(Destination==null)return;
            float distance=SurfaceDistance(Destination);
            DrawHeading(new Rect(x,y,265,22),pilot.InverseTransformPoint(Destination.Body.position),Destination.Name+" • "+distance.ToString("0")+" m",NavigationGold);
            if(distance<90)GUI.Label(new Rect(x,y+23,265,20),"SUPERFÍCIE PRÓXIMA • FREIE",warningText);
            var point=cockpit.WorldToViewportPoint(Destination.Body.position);
            if(point.z>0&&point.x>.05f&&point.x<.95f&&point.y>.42f&&point.y<.92f)
            {
                float px=point.x*Screen.width/unit,py=(1-point.y)*Screen.height/unit;
                Outline(new Rect(px-8,py-8,16,16),NavigationGold);
            }
        }
    }
}
