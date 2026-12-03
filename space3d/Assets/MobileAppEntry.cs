using UnityEngine;
using UnityEngine.SceneManagement;
using System;
using System.Runtime.InteropServices;

namespace PrimePro.Space3D
{
    // Consumes the native app's requested entry on first launch and on subsequent Intents.
    public sealed class MobileAppEntry : MonoBehaviour
    {
        string pending;
        float nextPoll;
        float nextHeartbeat;
        static MobileAppEntry instance;
        bool failed;
        string readyArea;
#if UNITY_IOS && !UNITY_EDITOR
        [DllImport("__Internal")] static extern IntPtr PPFUnityTakeEntry();
        [DllImport("__Internal")] static extern void PPFUnityReport(string kind,string message);
#endif
        [RuntimeInitializeOnLoadMethod(RuntimeInitializeLoadType.BeforeSceneLoad)]
        static void Boot()
        {
            if(Application.platform!=RuntimePlatform.Android&&Application.platform!=RuntimePlatform.IPhonePlayer)return;
            Ensure();
        }
        static MobileAppEntry Ensure()
        {
            if(instance!=null)return instance;
            var owner=new GameObject("PrimeProFast mobile entry");DontDestroyOnLoad(owner);
            return owner.AddComponent<MobileAppEntry>();
        }
        public static void RequestCampaign() { Ensure().pending="campaign"; }
        void Awake()
        {
            instance=this;
            Application.logMessageReceivedThreaded+=OnLog;
            Report("stage","Runtime Unity iniciado; preparando campanha.");
        }
        void OnDestroy()
        {
            Application.logMessageReceivedThreaded-=OnLog;
            if(instance==this)instance=null;
        }
        void OnLog(string message,string stack,LogType type)
        {
            if(failed||(type!=LogType.Exception&&type!=LogType.Error&&type!=LogType.Assert))return;
            failed=true;
            string detail=message+"\n"+stack;
            Report("error",detail.Length>5000?detail.Substring(0,5000):detail);
        }
        static void Report(string kind,string message)
        {
#if UNITY_IOS && !UNITY_EDITOR
            try { PPFUnityReport(kind,message); } catch(Exception) { }
#endif
        }
        public static void MarkReady(string area)
        {
            if(instance==null||instance.failed||instance.readyArea==area)return;
            instance.readyArea=area;
            Report("ready",area+" • interface inicializada");
        }
        void Update()
        {
#if UNITY_IOS && !UNITY_EDITOR
            if(Time.unscaledTime>=nextPoll)
            {
                nextPoll=Time.unscaledTime+.25f;
                string entry=Marshal.PtrToStringAnsi(PPFUnityTakeEntry());
                if(!string.IsNullOrEmpty(entry))pending=entry;
            }
#endif
#if UNITY_ANDROID && !UNITY_EDITOR
            if(Time.unscaledTime>=nextPoll)
            {
                nextPoll=Time.unscaledTime+.25f;
                using(var player=new AndroidJavaClass("com.unity3d.player.UnityPlayer"))
                using(var activity=player.GetStatic<AndroidJavaObject>("currentActivity"))
                using(var intent=activity.Call<AndroidJavaObject>("getIntent"))
                {
                    if(intent.Call<bool>("hasExtra","ppf_entry"))
                    {pending=intent.Call<string>("getStringExtra","ppf_entry");intent.Call("removeExtra","ppf_entry");}
                }
            }
#endif
            if(!failed&&readyArea==null&&Time.unscaledTime>=nextHeartbeat)
            {
                nextHeartbeat=Time.unscaledTime+5;
                Report("stage","Cena "+SceneManager.GetActiveScene().name+"; câmeras "+Camera.allCamerasCount+"; quadro "+Time.frameCount+"; tela "+Screen.width+"x"+Screen.height+"; área "+GameScreen.SafeArea+". Aguardando interface.");
            }
            if(pending==null)return;
            if(pending=="campaign")
            {
                if(SceneManager.GetActiveScene().name!=Manhattan.CityCampaignTravel.SpaceScene)
                {if(!loading){loading=true;Manhattan.CityCampaignTravel.OpenCentral();}return;}
                loading=false;
                if(CampaignEntry.Instance==null)return;
                CampaignEntry.RequestMenu();pending=null;return;
            }
            if(pending=="city")
            {
                pending=null;
                if(SceneManager.GetActiveScene().name!=Manhattan.CityCampaignTravel.CityScene)Manhattan.CityCampaignTravel.OpenCity();
                return;
            }
            if(pending!="earth"&&pending!="space"){pending=null;return;}
            if(SceneManager.GetActiveScene().name!=Manhattan.CityCampaignTravel.SpaceScene)
            {if(!loading){loading=true;SceneManager.LoadSceneAsync(Manhattan.CityCampaignTravel.SpaceScene);}return;}
            loading=false;
            if(CampaignEntry.Instance==null)return;
            if(pending=="earth")CampaignEntry.Instance.StartEarth(0);else CampaignEntry.Instance.RequestSpace(true);
            pending=null;
        }
        bool loading;
    }
}
