using UnityEngine;

namespace PrimePro.Manhattan
{
    public sealed partial class ManhattanDrive
    {
        Transform rescueShip,extractionBeacon;
        Material rescueFinish;
        readonly System.Collections.Generic.List<Vector3> extractionRoute=new System.Collections.Generic.List<Vector3>();
        int extractionRouteIndex;
        bool cameraBoarded;
        void SpawnRescueShip()
        {
            rescueShip=new GameObject("Ícaro • rescue transport").transform;rescueShip.SetParent(combatRoot,false);
            if(rescueFinish==null)rescueFinish=PremiumMat("Rescue ceramic",new Color(.48f,.53f,.58f),.62f,1);
            var finish=rescueFinish;
            var hullMesh=PrimePro.Space3D.VehicleCraft.Loft("Rescue transport continuous hull",new[]{new Vector3(1.8f,0,-5.5f),new Vector3(3.1f,0,-3),new Vector3(3.25f,.1f,1),new Vector3(2.4f,.05f,4),new Vector3(.25f,-.15f,6.3f)},1);
            districtMeshes.Add(hullMesh);var hull=new GameObject("Rescue transport sculpted hull");hull.transform.SetParent(rescueShip,false);hull.AddComponent<MeshFilter>().sharedMesh=hullMesh;hull.AddComponent<MeshRenderer>().sharedMaterial=finish;
            foreach(float side in new[]{-1f,1f})
            {
                var top=new[]{new Vector3(side*2.3f,.08f,1),new Vector3(side*6.7f,-.08f,-1),new Vector3(side*6.3f,-.08f,-3.4f),new Vector3(side*2.3f,.08f,-3.7f)};
                var vertices=new System.Collections.Generic.List<Vector3>(top);foreach(var point in top)vertices.Add(point-Vector3.up*.18f);
                var triangles=new System.Collections.Generic.List<int>(new[]{0,1,2,0,2,3,4,6,5,4,7,6,0,4,5,0,5,1,1,5,6,1,6,2,2,6,7,2,7,3,3,7,4,3,4,0});
                if(side>0)for(int i=0;i<triangles.Count;i+=3){int swap=triangles[i+1];triangles[i+1]=triangles[i+2];triangles[i+2]=swap;}
                CockpitMesh("Swept airfoil rescue wing",rescueShip,vertices,triangles,finish);
                CombatPart(PrimitiveType.Cylinder,"VTOL engine",rescueShip,new Vector3(side*5,-.4f,-1),new Vector3(1.6f,.5f,1.6f),metal);
                CombatPart(PrimitiveType.Cylinder,"VTOL glow",rescueShip,new Vector3(side*5,-.95f,-1),new Vector3(1.3f,.08f,1.3f),shotPaint);
                Box("Landing gear",new Vector3(side*2,-2.1f,-2),new Vector3(.25f,2.4f,.25f),metal,rescueShip,false);
                Box("Landing skid",new Vector3(side*2,-3.3f,-2),new Vector3(.7f,.22f,4),metal,rescueShip,false);
                Box("Bridge pillar",new Vector3(side*2,2,3.3f),new Vector3(.14f,2.3f,.14f),metal,rescueShip,false);
            }
            BeveledPart("Bridge dashboard",rescueShip,new Vector3(0,1.15f,3.3f),new Vector3(4.3f,.3f,.65f),.12f,finish);
            Box("Bridge frame",new Vector3(0,3.15f,3.3f),new Vector3(4.3f,.16f,.16f),metal,rescueShip,false);
            Box("Cargo ramp",new Vector3(0,-2.2f,-5.3f),new Vector3(3,.16f,4.5f),finish,rescueShip,false);
            Label("ICARO  /  M1",new Vector3(0,1.4f,3.2f),Quaternion.Euler(0,180,0),.035f,rescueShip);
            rescueShip.position=ExtractionPoint+new Vector3(60,80,50);rescueShip.rotation=Quaternion.identity;
            if(extractionBeacon==null)
            {
                extractionBeacon=new GameObject("Extraction area").transform;extractionBeacon.SetParent(combatRoot,false);
                extractionBeacon.gameObject.AddComponent<MeshFilter>().sharedMesh=routeMarker.GetComponent<MeshFilter>().sharedMesh;
                extractionBeacon.gameObject.AddComponent<MeshRenderer>().sharedMaterial=shotPaint;
            }
            extractionBeacon.gameObject.SetActive(true);extractionBeacon.position=ExtractionPoint+Vector3.up*.05f;
            extractionRoute.Clear();extractionRouteIndex=0;
            foreach(int node in CityRoads.Path(CityRoads.Node(Car.position.x,Car.position.z),CityRoads.Node(80,0)))
            {var point=CityRoads.Position(node);extractionRoute.Add(new Vector3(point.X,0,point.Z));}
            extractionRoute.Add(new Vector3(80,0,40));extractionRoute.Add(new Vector3(120,0,40));
        }
        void RestoreDriverSeat()
        {
            if(DriverCamera&&Car)
            {
                DriverCamera.transform.SetParent(Car.transform,false);DriverCamera.transform.localPosition=authoredCockpit?authoredEye:new Vector3(-.4f,1.17f,-.65f);DriverCamera.transform.localRotation=Quaternion.Euler(detailedCockpit?0:authoredCockpit?4:0,0,0);
            }
            cameraBoarded=false;if(extractionBeacon)extractionBeacon.gameObject.SetActive(false);
        }
        void UpdateRescue(float dt)
        {
            if(rescueShip&&ground.Phase==GroundPhase.Extraction)
            {
                while(extractionRouteIndex<extractionRoute.Count-1&&new Vector2(Car.position.x-extractionRoute[extractionRouteIndex].x,Car.position.z-extractionRoute[extractionRouteIndex].z).sqrMagnitude<144)extractionRouteIndex++;
                float t=Mathf.SmoothStep(0,1,Mathf.Clamp01(ground.PhaseTime/12));
                rescueShip.position=ExtractionPoint+Vector3.Lerp(new Vector3(60,80,50),new Vector3(0,3.41f,0),t);
                extractionBeacon.localScale=Vector3.one*(1+Mathf.Sin(ground.Time*2)*.035f);
            }
            if(ground.Phase==GroundPhase.Boarding&&!cameraBoarded&&ground.PhaseTime>=1.4f)
            {
                DriverCamera.transform.SetParent(rescueShip,false);DriverCamera.transform.localPosition=new Vector3(0,2.2f,2);DriverCamera.transform.localRotation=Quaternion.identity;cameraBoarded=true;
                if(extractionBeacon)extractionBeacon.gameObject.SetActive(false);
            }
            if(rescueShip&&ground.Phase==GroundPhase.Ascent)
            {
                float t=ground.PhaseTime/9;
                rescueShip.position=ExtractionPoint+new Vector3(0,3.41f+t*t*330,t*t*110);
                DriverCamera.transform.localRotation=Quaternion.Slerp(DriverCamera.transform.localRotation,Quaternion.Euler(-12,0,0),dt*2);
            }
            if(ground.Phase==GroundPhase.SpaceReady&&!transitionPending&&Application.isPlaying)
            {
                transitionPending=CityCampaignTravel.FirstSpace();
                if(!transitionPending)Radio("A cena espacial não está disponível neste build. Use a compilação da campanha completa.",20);
            }
        }
    }
}
