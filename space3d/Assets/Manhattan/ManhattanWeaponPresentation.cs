using UnityEngine;

namespace PrimePro.Manhattan
{
    public sealed partial class ManhattanDrive
    {
        int groundWeapon;
        float muzzleUntil;
        readonly System.Collections.Generic.List<Transform> muzzleGlows=new System.Collections.Generic.List<Transform>();
        string GroundWeaponName => groundWeapon==1?"DUPLO":groundWeapon==2?"DISPERSÃO":"CANHÃO";
        void SelectGroundWeapon(int mode)
        {
            groundWeapon=Mathf.Clamp(mode,0,2);
            Radio("Arma: "+GroundWeaponName+" • Ctrl / botão TIRO. J: pulso.",3);
        }
        void BuildDefenceMounts()
        {
            foreach(int side in new[]{-1,1})
            {
                var mount=new GameObject("Integrated defence pod").transform;mount.SetParent(Car.transform,false);mount.localPosition=new Vector3(side*.63f,.52f,1.6f);
                CombatPart(PrimitiveType.Sphere,"Armoured fairing",mount,Vector3.zero,new Vector3(.24f,.17f,.7f),metal);
                var barrel=CombatPart(PrimitiveType.Cylinder,"Accelerator barrel",mount,new Vector3(0,.03f,.25f),new Vector3(.09f,.28f,.09f),metal);barrel.localRotation=Quaternion.Euler(90,0,0);
                var glow=CombatPart(PrimitiveType.Sphere,"Muzzle lens",mount,new Vector3(0,.03f,.54f),new Vector3(.07f,.07f,.025f),shotPaint);muzzleGlows.Add(glow);
                for(int vent=0;vent<4;vent++)Box("Pod cooling fin",new Vector3(0,.07f,-.22f+vent*.08f),new Vector3(.18f,.07f,.018f),dark,mount,false);
                foreach(var renderer in mount.GetComponentsInChildren<Renderer>())renderer.gameObject.layer=12;
            }
        }
        void UpdateDefencePresentation()
        {
            foreach(var glow in muzzleGlows)if(glow)glow.localScale=Vector3.one*(ground!=null&&ground.Time<muzzleUntil?.14f:.055f);
        }
        void RefineGroundEnemy(Transform root,bool boss,float size)
        {
            var armour=boss?bossPaint:hostilePaint;
            foreach(int side in new[]{-1,1})
            {
                var pod=CombatPart(PrimitiveType.Sphere,"Engine nacelle",root,new Vector3(side*1.4f,-.04f,-.1f)*size,new Vector3(.75f,.5f,1.55f)*size,armour);
                CombatPart(PrimitiveType.Sphere,"Exhaust core",root,new Vector3(side*1.4f,-.07f,-.85f)*size,new Vector3(.38f,.2f,.07f)*size,shotPaint);
                var gun=CombatPart(PrimitiveType.Cylinder,"Drone cannon",root,new Vector3(side*.65f,-.17f,1.1f)*size,new Vector3(.15f,.65f,.15f)*size,metal);gun.localRotation=Quaternion.Euler(90,0,0);
                for(int fin=0;fin<3;fin++)Box("Drone radiator",new Vector3(side*.75f,.3f,-.6f+fin*.22f)*size,new Vector3(.3f,.035f,.11f)*size,metal,root,false);
                CockpitBeam("Armour seam",root,new Vector3(side*.35f,.37f,-.8f)*size,new Vector3(side*.55f,.37f,.65f)*size,.025f*size,hostileCore);
            }
            CombatPart(PrimitiveType.Sphere,"Sensor canopy",root,new Vector3(0,.37f,.25f)*size,new Vector3(.75f,.28f,.9f)*size,glass);
            if(boss)for(int i=-1;i<=1;i++)CombatPart(PrimitiveType.Sphere,"Command sensor",root,new Vector3(i*.25f,.2f,1.2f)*size,new Vector3(.14f,.14f,.1f)*size,hostileCore);
        }
    }
}
