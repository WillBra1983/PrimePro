using UnityEngine;

namespace PrimePro.Manhattan
{
    public sealed partial class ManhattanDrive
    {
        Vector3 AdvanceRunner(GroundEnemy enemy,Vector3 p,float distance,float dt)
        {
            var point=CityRoads.Position(enemy.RouteNode);
            Vector3 target=new Vector3(point.X,p.y,point.Z);
            if(Vector2.Distance(new Vector2(p.x,p.z),new Vector2(target.x,target.z))<.6f)
            {
                int current=enemy.RouteNode,w=CityRoads.Width;
                int[] choices={current%w>0?current-1:-1,current%w<w-1?current+1:-1,current>=w?current-w:-1,current<CityRoads.Count-w?current+w:-1};
                float best=float.MinValue;int selected=-1;
                foreach(int next in choices)
                {
                    if(next<0||next==enemy.PreviousNode)continue;
                    var candidate=CityRoads.Position(next);
                    float score=(new Vector2(candidate.X-Car.position.x,candidate.Z-Car.position.z)).sqrMagnitude;
                    // Small deterministic variation breaks identical convoys; no random allocations per frame.
                    score+=Mathf.Sin(enemy.Id*17+next*3)*700;
                    if(score>best){best=score;selected=next;}
                }
                if(selected<0)selected=enemy.PreviousNode>=0?enemy.PreviousNode:current;
                enemy.PreviousNode=current;enemy.RouteNode=selected;
                point=CityRoads.Position(selected);target=new Vector3(point.X,p.y,point.Z);
            }
            float speed=enemy.Boss?10:14;
            if(distance>145)speed*=.6f; // A distant target remains catchable; it never teleports back.
            return Vector3.MoveTowards(p,target,speed*dt);
        }
        string PursuitHint()
        {
            GroundEnemy nearest=null;float distance=float.MaxValue;
            foreach(var enemy in groundEnemies)
            {
                if(!enemy.Runner||enemy.Health<=0)continue;
                float d=Vector3.Distance(Car.position,enemy.Body.position);
                if(d<distance){distance=d;nearest=enemy;}
            }
            if(nearest==null)return "";
            var path=CityRoads.Path(CityRoads.Node(Car.position.x,Car.position.z),CityRoads.Node(nearest.Body.position.x,nearest.Body.position.z));
            var point=CityRoads.Position(path.Length>1?path[1]:path[0]);
            Vector3 delta=new Vector3(point.X,Car.position.y,point.Z)-Car.position;
            if(delta.sqrMagnitude<16)delta=nearest.Body.position-Car.position;
            float angle=Vector3.SignedAngle(Car.transform.forward,delta,Vector3.up);
            string turn=Mathf.Abs(angle)>140?"RETORNE":angle>35?"DIREITA":angle< -35?"ESQUERDA":"EM FRENTE";
            return "PERSEGUIÇÃO • "+Mathf.RoundToInt(distance)+" m • "+turn;
        }
    }
}
