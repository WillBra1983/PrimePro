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
#if UNITY_IOS && !UNITY_EDITOR
        [DllImport("__Internal")] static extern IntPtr PPFUnityTakeEntry();
#endif
        [RuntimeInitializeOnLoadMethod(RuntimeInitializeLoadType.AfterSceneLoad)]
        static void Boot()
        {
            if(Application.platform!=RuntimePlatform.Android&&Application.platform!=RuntimePlatform.IPhonePlayer)return;
            var owner=new GameObject("PrimeProFast mobile entry");DontDestroyOnLoad(owner);owner.AddComponent<MobileAppEntry>();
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
            if(pending==null)return;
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
