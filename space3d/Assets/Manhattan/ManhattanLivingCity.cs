using System.Collections.Generic;
using UnityEngine;

namespace PrimePro.Manhattan
{
    public sealed partial class ManhattanDrive
    {
        Material leafLight,leafShade,skin,clothes,animalCoat;
        Material[] residentClothes;
        Material citySky;
        Light citySun;
        float cityHour=15,cityClock;
        public float CityHour => cityHour;
        readonly List<CityWalker> residents=new List<CityWalker>();
        sealed class CityWalker
        {
            public Transform Root;public Transform[] Legs,Arms;
            public Vector3 A,B;public float Progress,Speed,Phase;public bool Animal;
        }
        void TreeBranch(Vector3 a,Vector3 b,float radius)
        {
            var branch=CylinderDetail("Tapered tree branch",(a+b)*.5f,new Vector3(radius,(b-a).magnitude*.5f,radius),wood);
            branch.transform.rotation=Quaternion.FromToRotation(Vector3.up,b-a);
        }
        void BuildBranchTree(Vector3 origin,float scale,int seed)
        {
            if(!leafLight){leafLight=Mat("Sunlit leaves",new Color(.43f,.61f,.28f));leafShade=Mat("Shaded leaves",new Color(.14f,.36f,.24f));}
            var rng=new System.Random(seed+7919);
            TreeBranch(origin,origin+new Vector3(.15f,4.7f,0)*scale,.24f*scale);
            var lightV=new List<Vector3>();var darkV=new List<Vector3>();var lightT=new List<int>();var darkT=new List<int>();
            for(int branch=0;branch<9;branch++)
            {
                float a=branch*2.39996f;
                Vector3 start=origin+new Vector3(.08f,2.2f+branch*.21f,0)*scale;
                Vector3 end=origin+new Vector3(Mathf.Cos(a)*(1.5f+branch%3*.35f),4.1f+branch%4*.55f,Mathf.Sin(a)*(1.5f+branch%3*.35f))*scale;
                TreeBranch(start,end,.13f*scale);
                TreeBranch(Vector3.Lerp(start,end,.65f),end+new Vector3(.35f,.7f,.25f)*scale,.065f*scale);
                for(int j=0;j<22;j++)
                {
                    Vector3 p=end+new Vector3((float)rng.NextDouble()*2-1,(float)rng.NextDouble()*1.5f-.3f,(float)rng.NextDouble()*2-1)*scale;
                    var q=Quaternion.Euler(rng.Next(20,155),rng.Next(360),rng.Next(360));
                    Vector3 x=q*Vector3.right*.38f*scale,z=q*Vector3.forward*.57f*scale;
                    var v=j%3==0?darkV:lightV;var t=j%3==0?darkT:lightT;int n=v.Count;
                    v.Add(p-z);v.Add(p-x);v.Add(p+z);v.Add(p+x);v.Add(p+q*Vector3.up*.13f*scale);
                    for(int k=0;k<5;k++)v.Add(v[n+k]);
                    for(int k=0;k<4;k++){int next=(k+1)%4;t.AddRange(new[]{n+k,n+next,n+4,n+9,n+5+next,n+5+k});}
                }
            }
            CockpitMesh("Individual sunlit foliage",districtRoot,lightV,lightT,leafLight);
            CockpitMesh("Individual shaded foliage",districtRoot,darkV,darkT,leafShade);
        }
        void SetupLivingCity(Light sun)
        {
            citySun=sun;citySky=RenderSettings.skybox;
            skin=Mat("Residents • skin",new Color(.66f,.43f,.29f));
            clothes=Mat("Residents • clothing",new Color(.2f,.38f,.57f));animalCoat=Mat("Dogs • coat",new Color(.57f,.35f,.17f));
            residentClothes=new[]{clothes,Mat("Residents • burgundy",new Color(.47f,.15f,.2f)),Mat("Residents • ochre",new Color(.64f,.43f,.16f))};
            for(int i=0;i<18;i++)
            {
                int side=i%2==0?1:-1,block=i/6-2;
                float x=side*(11.3f+i%3*.2f),z=block*80;
                SpawnWalker(new Vector3(x,.3f,z+19),new Vector3(x,.3f,z+61),i,false);
            }
            for(int i=0;i<4;i++)SpawnWalker(new Vector3(102+i*9,.34f,60),new Vector3(102+i*9,.34f,19),i+30,true);
            ApplyCityTime(15);
        }
        Transform ActorPart(PrimitiveType type,string name,Transform parent,Vector3 p,Vector3 size,Material material)
            => CombatPart(type,name,parent,p,size,material);
        void SpawnWalker(Vector3 a,Vector3 b,int index,bool animal)
        {
            var root=new GameObject(animal?"Park dog":"Sidewalk resident").transform;root.SetParent(transform,false);
            var legs=new Transform[animal?4:2];var arms=new Transform[animal?0:2];var jacket=residentClothes[index%residentClothes.Length];
            if(animal)
            {
                var body=ActorPart(PrimitiveType.Capsule,"Dog torso",root,new Vector3(0,.5f,0),new Vector3(.28f,.48f,.3f),animalCoat);body.localRotation=Quaternion.Euler(90,0,0);
                ActorPart(PrimitiveType.Capsule,"Dog muzzle",root,new Vector3(0,.66f,.42f),new Vector3(.22f,.23f,.32f),animalCoat);
                foreach(int side in new[]{-1,1})ActorPart(PrimitiveType.Capsule,"Dog ear",root,new Vector3(side*.1f,.81f,.35f),new Vector3(.08f,.13f,.1f),dark);
                var tail=ActorPart(PrimitiveType.Capsule,"Dog tail",root,new Vector3(0,.7f,-.42f),new Vector3(.07f,.22f,.07f),animalCoat);tail.localRotation=Quaternion.Euler(-40,0,0);
                for(int i=0;i<4;i++){legs[i]=ActorPart(PrimitiveType.Capsule,"Dog leg",root,new Vector3(i%2==0?-.11f:.11f,.26f,i<2?.24f:-.24f),new Vector3(.08f,.22f,.08f),animalCoat);}
            }
            else
            {
                ActorPart(PrimitiveType.Capsule,"Jacket",root,new Vector3(0,1.12f,0),new Vector3(.4f,.37f,.27f),jacket);
                ActorPart(PrimitiveType.Sphere,"Head",root,new Vector3(0,1.68f,0),new Vector3(.26f,.32f,.27f),skin);
                foreach(float side in new[]{-1f,1f})ActorPart(PrimitiveType.Sphere,"Eye",root,new Vector3(side*.052f,1.71f,.125f),Vector3.one*.024f,dark);
                ActorPart(PrimitiveType.Sphere,"Nose",root,new Vector3(0,1.66f,.145f),new Vector3(.045f,.065f,.06f),skin);
                ActorPart(PrimitiveType.Sphere,"Hair",root,new Vector3(0,1.79f,-.025f),new Vector3(.27f,.16f,.26f),dark);
                foreach(int side in new[]{-1,1})
                {
                    var arm=ActorPart(PrimitiveType.Capsule,"Sleeve",root,new Vector3(side*.26f,1.08f,0),new Vector3(.13f,.28f,.13f),jacket);arms[side<0?0:1]=arm;
                    ActorPart(PrimitiveType.Sphere,"Hand",arm,new Vector3(0,-1.1f,0),new Vector3(.85f,.42f,.85f),skin);
                    int i=side<0?0:1;legs[i]=ActorPart(PrimitiveType.Capsule,"Trouser leg",root,new Vector3(side*.11f,.46f,0),new Vector3(.14f,.34f,.15f),dark);
                    ActorPart(PrimitiveType.Capsule,"Shoe",legs[i],new Vector3(0,-.85f,.15f),new Vector3(.95f,.25f,1.45f),dark);
                }
            }
            residents.Add(new CityWalker{Root=root,Legs=legs,Arms=arms,A=a,B=b,Speed=animal?1.7f:.9f+index%4*.12f,Progress=index*.91f,Phase=index,Animal=animal});
            root.position=Vector3.Lerp(a,b,Mathf.PingPong(index*.91f/Vector3.Distance(a,b),1));root.rotation=Quaternion.LookRotation(b-a);
        }
        public void ApplyCityTime(float hour)
        {
            cityHour=Mathf.Repeat(hour,24);
            if(!citySun||!citySky)return;
            float angle=(cityHour-6)*15*Mathf.Deg2Rad;
            Vector3 direction=new Vector3(Mathf.Cos(angle)*.7f,Mathf.Sin(angle),.35f).normalized;
            float day=Mathf.SmoothStep(0,1,Mathf.InverseLerp(-.12f,.22f,direction.y));
            citySun.transform.rotation=Quaternion.LookRotation(direction.y>0?-direction:direction);
            citySun.intensity=Mathf.Lerp(.23f,1.15f,day);citySun.color=Color.Lerp(new Color(.4f,.52f,.83f),new Color(1,.9f,.74f),day);
            var finish=GetComponent<PrimePro.Space3D.PremiumVehicleSurface>();if(finish)finish.SetDaylight(day);
            citySky.SetVector("_SunDirection",direction);citySky.SetFloat("_Day",day);
            RenderSettings.ambientSkyColor=Color.Lerp(new Color(.19f,.24f,.36f),new Color(.65f,.76f,.85f),day);
            RenderSettings.ambientEquatorColor=Color.Lerp(new Color(.16f,.2f,.28f),new Color(.52f,.56f,.57f),day);
            RenderSettings.ambientGroundColor=Color.Lerp(new Color(.075f,.09f,.13f),new Color(.28f,.29f,.27f),day);
            RenderSettings.fogColor=Color.Lerp(new Color(.035f,.055f,.11f),new Color(.62f,.7f,.78f),day);
            UpdateHeadlightState();
            lamp.SetColor("_EmissionColor",Color.Lerp(new Color(1,.73f,.36f)*1.5f,new Color(.25f,.21f,.13f),day));
        }
        void UpdateLivingCity()=>StepLivingCity(Mathf.Min(Time.deltaTime,.1f));
        void StepLivingCity(float dt)
        {
            if(paused||GroundCinematic)return;
            cityClock+=dt;
            // One full day takes 24 minutes; the pause menu can preview any quarter-day.
            if(cityClock>=.25f){ApplyCityTime(cityHour+cityClock/60);cityClock=0;}
            foreach(var actor in residents)
            {
                if(!actor.Root)continue;
                actor.Root.gameObject.SetActive((actor.Root.position-DriverCamera.transform.position).sqrMagnitude<110*110);
                float alarm=GroundBusy&&Vector3.Distance(actor.Root.position,Car.position)<35?1.8f:1;
                actor.Progress+=dt*actor.Speed*alarm;
                float distance=Vector3.Distance(actor.A,actor.B),t=Mathf.PingPong(actor.Progress/distance,1);
                Vector3 next=Vector3.Lerp(actor.A,actor.B,t),delta=next-actor.Root.position;
                if(delta.sqrMagnitude>.00001f)actor.Root.rotation=Quaternion.Slerp(actor.Root.rotation,Quaternion.LookRotation(delta),dt*8);
                actor.Root.position=next;
                for(int j=0;j<actor.Arms.Length;j++)actor.Arms[j].localRotation=Quaternion.Euler(-Mathf.Sin(actor.Progress*6+j*Mathf.PI)*18,0,0);
                for(int j=0;j<actor.Legs.Length;j++)actor.Legs[j].localRotation=Quaternion.Euler(Mathf.Sin(actor.Progress*6+j*Mathf.PI)*23,0,0);
            }
        }
    }
}
