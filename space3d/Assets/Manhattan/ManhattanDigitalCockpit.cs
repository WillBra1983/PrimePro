using UnityEngine;
namespace PrimePro.Manhattan
{
    public sealed partial class ManhattanDrive
    {
        TextMesh digitalSpeed,digitalGear,digitalRpm;
        TextMesh CabinText(string text,Transform parent,Vector3 position,float size,Color color)
        {
            Label(text,position,Quaternion.Euler(0,180,0),size,parent);
            var tm=parent.GetChild(parent.childCount-1).GetComponent<TextMesh>();tm.fontSize=64;tm.color=color;return tm;
        }
        void UpdateDigitalCockpit()
        {
            if(!digitalSpeed)return;
            digitalSpeed.text=Mathf.RoundToInt(Mathf.Abs(SignedSpeed)*3.6f).ToString();
            digitalGear.text=GearLabel();digitalRpm.text=Mathf.RoundToInt(EngineRpm)+" RPM";
        }
    }
}
