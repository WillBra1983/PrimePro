using UnityEngine;
using UnityEngine.Rendering;

namespace PrimePro.Manhattan
{
    public sealed partial class ManhattanDrive
    {
        const string TrialBestKey="ppf.manhattan.trial.v1.best";
        static readonly TrialPoint[] TrialRoute={new TrialPoint(4,-84),new TrialPoint(84,-84),new TrialPoint(84,4),new TrialPoint(-4,4),new TrialPoint(-4,-115)};
        CityTrial trial;
        Transform routeMarker;
        bool showCityMap;
        float bestTrial,nextImpactPenalty;
        void SetupRoute()
        {
            trial=new CityTrial(TrialRoute);bestTrial=PlayerPrefs.GetFloat(TrialBestKey,0);
            var mesh=new Mesh {name="Checkpoint road ring"};const int count=48;
            var vertices=new Vector3[count*2];var triangles=new int[count*6];
            for(int i=0;i<count;i++)
            {
                float angle=i*Mathf.PI*2/count;
                vertices[i*2]=new Vector3(Mathf.Cos(angle)*6.8f,0,Mathf.Sin(angle)*6.8f);
                vertices[i*2+1]=new Vector3(Mathf.Cos(angle)*7.05f,0,Mathf.Sin(angle)*7.05f);
                int j=(i+1)%count;
                triangles[i*6]=i*2;triangles[i*6+1]=j*2;triangles[i*6+2]=i*2+1;
                triangles[i*6+3]=i*2+1;triangles[i*6+4]=j*2;triangles[i*6+5]=j*2+1;
            }
            mesh.vertices=vertices;mesh.triangles=triangles;mesh.RecalculateNormals();mesh.RecalculateBounds();districtMeshes.Add(mesh);
            routeMarker=new GameObject("Trial • next checkpoint").transform;routeMarker.SetParent(transform,false);
            routeMarker.gameObject.AddComponent<MeshFilter>().sharedMesh=mesh;
            var renderer=routeMarker.gameObject.AddComponent<MeshRenderer>();renderer.sharedMaterial=Mat("Checkpoint turquoise",new Color(.12f,.85f,.7f));
            renderer.shadowCastingMode=ShadowCastingMode.Off;renderer.receiveShadows=false;routeMarker.gameObject.SetActive(false);
            var sensor=Car.gameObject.AddComponent<ManhattanImpact>();sensor.Owner=this;
        }
        void StartTrial()
        {
            if(!GroundActivities)return;
            ResetCar();trial.Start(Car.position.x,Car.position.z);nextImpactPenalty=0;
            Notice("Contrarrelógio: siga os cinco pontos. Contato forte: +3 s.");
        }
        void CancelTrial()
        {
            if(trial==null)return;
            trial.Cancel();if(routeMarker)routeMarker.gameObject.SetActive(false);
        }
        void UpdateRoute()
        {
            if(trial==null||!Car)return;
            if(GroundActivities&&Input.GetKeyDown(KeyCode.G)) {if(trial.Active)CancelTrial();else StartTrial();}
            if(Input.GetKeyDown(KeyCode.M))showCityMap=!showCityMap;
            if(Input.GetKeyDown(KeyCode.Escape)&&trial.Active)CancelTrial();
            if(trial.Active)
            {
                trial.Advance(Car.position.x,Car.position.z,Time.deltaTime,paused);
                if(trial.Finished)
                {
                    if(bestTrial<=0||trial.Total<bestTrial)
                    {bestTrial=trial.Total;PlayerPrefs.SetFloat(TrialBestKey,bestTrial);PlayerPrefs.Save();Notice("Novo melhor tempo: "+FormatTrial(trial.Total));}
                    else Notice("Percurso concluído: "+FormatTrial(trial.Total));
                }
            }
            routeMarker.gameObject.SetActive(trial.Active);
            if(trial.Active)routeMarker.position=new Vector3(trial.Target.X,.12f,trial.Target.Z);
        }
        public void RegisterTrialImpact(Collision collision)
        {
            if(trial==null||!trial.Active||paused||Time.time<nextImpactPenalty||collision.relativeVelocity.magnitude<2)return;
            bool sideImpact=false;
            foreach(var contact in collision.contacts)if(Mathf.Abs(contact.normal.y)<.6f)sideImpact=true;
            if(!sideImpact)return;
            trial.AddCollisionPenalty();nextImpactPenalty=Time.time+2;Notice("Contato forte • +3 segundos");
        }
        static string FormatTrial(float seconds)
            => ((int)seconds/60).ToString("00")+":"+(seconds%60).ToString("00.0");
        string NextRouteHint()
        {
            Vector3 delta=new Vector3(trial.Target.X,Car.position.y,trial.Target.Z)-Car.position;
            float angle=Vector3.SignedAngle(Car.transform.forward,delta,Vector3.up);
            string direction=Mathf.Abs(angle)>140?"Retorne com cuidado":angle>35?"Siga à direita":angle< -35?"Siga à esquerda":"Siga em frente";
            return direction+" • "+Mathf.RoundToInt(delta.magnitude)+" m";
        }
        Vector2 MapPoint(Rect rect,float x,float z)
            => new Vector2(rect.center.x+x/590*rect.width,rect.center.y-z/590*rect.height);
        void MapLine(Vector2 a,Vector2 b,Color color,float width=2)
        {
            var previous=GUI.matrix;var previousColor=GUI.color;
            try
            {
                GUI.color=color;GUIUtility.RotateAroundPivot(Mathf.Atan2(b.y-a.y,b.x-a.x)*Mathf.Rad2Deg,a);
                GUI.DrawTexture(new Rect(a.x,a.y-width/2,Vector2.Distance(a,b),width),Texture2D.whiteTexture);
            }
            finally {GUI.matrix=previous;GUI.color=previousColor;}
        }
        void MapDot(Vector2 point,Color color,float size)
        {
            Color previous=GUI.color;GUI.color=color;GUI.DrawTexture(new Rect(point.x-size/2,point.y-size/2,size,size),Texture2D.whiteTexture);GUI.color=previous;
        }
        void DrawMiniMap(Rect rect)
        {
            GUI.Box(rect,"");
            for(int i=-CityRoads.Radius;i<=CityRoads.Radius;i++)
            {
                MapLine(MapPoint(rect,i*80,-280),MapPoint(rect,i*80,280),new Color(.4f,.45f,.48f),4);
                MapLine(MapPoint(rect,-280,i*80),MapPoint(rect,200,i*80),new Color(.4f,.45f,.48f),4);
            }
            if(trial.Active)
            {
                Vector2 previous=MapPoint(rect,4,-115);
                for(int i=0;i<TrialRoute.Length;i++)
                {
                    var p=MapPoint(rect,TrialRoute[i].X,TrialRoute[i].Z);MapLine(previous,p,i<trial.Next?Color.gray:new Color(.1f,.85f,.65f));previous=p;
                }
                MapDot(MapPoint(rect,trial.Target.X,trial.Target.Z),Color.yellow,8);
            }
            var player=MapPoint(rect,Car.position.x,Car.position.z);
            DrawGroundMap(rect);
            MapDot(player,Color.white,6);MapLine(player,player+new Vector2(Car.transform.forward.x,-Car.transform.forward.z)*12,Color.white,2);
            GUI.Label(new Rect(rect.x+5,rect.y+2,40,20),"N ↑");
        }
    }
    public sealed class ManhattanImpact : MonoBehaviour
    {
        public ManhattanDrive Owner;
        void OnCollisionEnter(Collision collision) {if(Owner){Owner.RegisterTrialImpact(collision);Owner.RegisterGroundCollision(collision);}}
    }
}
