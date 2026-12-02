using UnityEngine;
using UnityEngine.SceneManagement;

namespace PrimePro.Manhattan
{
    public static class CityCampaignTravel
    {
        public const string CityScene="ManhattanDrive",SpaceScene="SectorEntry";
        static bool enterFirstSpace;
        [RuntimeInitializeOnLoadMethod(RuntimeInitializeLoadType.SubsystemRegistration)]
        static void Reset()
        {
            enterFirstSpace=false;
            SceneManager.sceneLoaded-=SceneReady;
            SceneManager.sceneLoaded+=SceneReady;
        }
        static void SceneReady(Scene scene,LoadSceneMode mode)
        {
            if(scene.name==CityScene)
            {
                if(Object.FindFirstObjectByType<ManhattanDrive>()==null)new GameObject("Operação Manhattan").AddComponent<ManhattanDrive>();
                return;
            }
            if(scene.name!=SpaceScene)return;
            bool opening=ConsumeFirstSpace();
            var entry=Object.FindFirstObjectByType<PrimePro.Space3D.CampaignEntry>();
            if(entry==null&&Object.FindFirstObjectByType<PrimePro.Space3D.SectorFlight>()==null)
                entry=new GameObject(PrimePro.Space3D.CampaignStory.Title).AddComponent<PrimePro.Space3D.CampaignEntry>();
            if(opening&&entry!=null)entry.RequestSpace(true);
        }
        public static bool ConsumeFirstSpace()
        {bool requested=enterFirstSpace;enterFirstSpace=false;return requested;}
        public static bool OpenCity() => Load(CityScene);
        public static bool OpenCentral() {enterFirstSpace=false;return Load(SpaceScene);}
        public static bool FirstSpace()
        {
            enterFirstSpace=true;
            if(Load(SpaceScene))return true;
            enterFirstSpace=false;return false;
        }
        static bool Load(string scene)
        {
            if(Application.CanStreamedLevelBeLoaded(scene)) {SceneManager.LoadSceneAsync(scene,LoadSceneMode.Single);return true;}
#if UNITY_EDITOR
            string path=scene==CityScene?"Assets/Manhattan/ManhattanDrive.unity":"Assets/SectorEntry.unity";
            if(UnityEditor.AssetDatabase.LoadAssetAtPath<UnityEditor.SceneAsset>(path)!=null)
            {UnityEditor.SceneManagement.EditorSceneManager.LoadSceneAsyncInPlayMode(path,new LoadSceneParameters(LoadSceneMode.Single));return true;}
#endif
            Debug.LogError("Cena ausente no build: "+scene+". Inclua ManhattanDrive e SectorEntry.");return false;
        }
    }
}
