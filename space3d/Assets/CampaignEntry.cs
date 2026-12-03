using System;
using UnityEngine;

namespace PrimePro.Space3D
{
    public sealed class CampaignEntry : MonoBehaviour
    {
        public const string EarthKey = "ppf.primewar.earth.v1";
        public static CampaignEntry Instance { get; private set; }
        EarthProgress progress;
        EarthOperations earth;
        SectorFlight space;
        Camera frontCamera;
        int pending = -2;
        bool front = true, firstSpace;
        Vector2 scroll;
        string loadNotice;

        void Awake()
        {
            Instance = this;
            Application.targetFrameRate = 60;
            Input.compensateSensors = false;
            if (Application.isMobilePlatform)
            {
                Screen.autorotateToPortrait = Screen.autorotateToPortraitUpsideDown = false;
                Screen.autorotateToLandscapeLeft = Screen.autorotateToLandscapeRight = true;
                Screen.orientation = ScreenOrientation.AutoRotation;
            }
            try
            {
                progress = PlayerPrefs.HasKey(EarthKey) ? JsonUtility.FromJson<EarthProgress>(PlayerPrefs.GetString(EarthKey)) : new EarthProgress();
                if (progress == null) progress = new EarthProgress();
                progress.Validate();
            }
            catch (ArgumentException)
            {
                progress = new EarthProgress();
                loadNotice = "O perfil terrestre não pôde ser lido. O perfil espacial foi preservado.";
            }
            foreach (var c in Camera.allCameras) c.enabled = false;
            foreach (var l in FindObjectsOfType<AudioListener>()) l.enabled = false;
            var view = new GameObject("Central da campanha"); view.transform.SetParent(transform);
            frontCamera = view.AddComponent<Camera>();
            frontCamera.clearFlags = CameraClearFlags.SolidColor;
            frontCamera.backgroundColor = new Color(.025f, .045f, .075f);
        }

        public static void RequestMenu()
        {
            if (Instance != null) Instance.pending = -1;
        }
        public void RequestSpace(bool opening = false) { firstSpace = opening; pending = EarthCampaign.Count; }
        public void CompleteEarth(int stage, int score)
        {
            if (progress.Complete(stage, score)) Save();
        }
        public void StartEarth(int stage) { pending = Mathf.Clamp(stage, 0, progress.unlocked); }
        void Save()
        {
            PlayerPrefs.SetString(EarthKey, JsonUtility.ToJson(progress)); PlayerPrefs.Save();
        }
        void Update()
        {
            if (pending == -2) return;
            int next = pending; pending = -2;
            if (earth != null) earth.gameObject.SetActive(false);
            if (space != null) space.gameObject.SetActive(false);
            front = next == -1;
            frontCamera.enabled = front;
            if (front) { RenderSettings.fog = false; return; }
            if (next == EarthCampaign.Count)
            {
                RenderSettings.fog = false;
                if (space == null)
                {
                    var item = new GameObject("Campanha espacial preservada"); item.transform.SetParent(transform);
                    space = item.AddComponent<SectorFlight>();
                }
                else space.gameObject.SetActive(true);
                if (firstSpace) space.BeginOpeningMission();
                space.ActivateView();
            }
            else
            {
                progress.selected = next; Save();
                if (earth == null)
                {
                    var item = new GameObject("Operações terrestres"); item.transform.SetParent(transform);
                    earth = item.AddComponent<EarthOperations>();
                }
                earth.gameObject.SetActive(true); earth.Open(next, this);
            }
        }

        void OnGUI()
        {
            if (!front) return;
            PrimePro.Space3D.GameFont.ApplyGUI();
            Rect safe = PrimePro.Space3D.GameScreen.SafeArea;
            float unit = Mathf.Min(safe.width / 900f, safe.height / 540f);
            var original = GUI.matrix;
            try
            {
                GUI.matrix = Matrix4x4.TRS(new Vector3(safe.xMin + (safe.width - 900 * unit) * .5f, Screen.height - safe.yMax + (safe.height - 540 * unit) * .5f, 0), Quaternion.identity, Vector3.one * unit);
                var title = new GUIStyle(GUI.skin.label) { fontSize = 27, fontStyle = FontStyle.Bold };
                var text = new GUIStyle(GUI.skin.label) { fontSize = 15, wordWrap = true };
                var small = new GUIStyle(text) { fontSize = 12 };
                var key = new GUIStyle(GUI.skin.button) { fontSize = 15, alignment = TextAnchor.MiddleLeft, padding = new RectOffset(18,12,4,4) };
                GUI.Label(new Rect(30, 22, 830, 42), CampaignStory.Title, title);
                GUI.Label(new Rect(30, 71, 820, 50), "A guerra começa na Terra. Proteja as chaves, reúna sua equipe e alcance o núcleo M1 antes que a rede seja tomada.", text);
                GUI.Label(new Rect(30, 131, 530, 27), "PRÓLOGO • A QUEDA DA REDE", text);
                scroll = GUI.BeginScrollView(new Rect(30, 164, 530, 290), scroll, new Rect(0,0,508,EarthCampaign.Count * 63));
                for (int i = 0; i < EarthCampaign.Count; i++)
                {
                    bool enabled = GUI.enabled; GUI.enabled = i <= progress.unlocked;
                    string name = (i + 1).ToString("00") + "  " + EarthCampaign.For(i).Title;
                    if (i > progress.unlocked) name += "  •  Bloqueada";
                    else if (progress.best[i] > 0) name += "  •  " + progress.best[i] + " pts";
                    if (GUI.Button(new Rect(0,i*63,500,55), name, key)) StartEarth(i);
                    GUI.enabled = enabled;
                }
                GUI.EndScrollView();
                GUI.Box(new Rect(590, 136, 270, 318), "");
                GUI.Label(new Rect(610, 151, 230, 30), "CENTRAL MERSENNE", text);
                GUI.Label(new Rect(610, 194, 230, 88), "Lia • comunicações\nÍcaro • cobertura aérea\nNoa • engenharia\nCidade → resgate → núcleo M1.", text);
                if(GUI.Button(new Rect(610,290,230,42),"Operação Manhattan • cidade"))PrimePro.Manhattan.CityCampaignTravel.OpenCity();
                if (GUI.Button(new Rect(610, 342, 230, 55), "Campanha espacial • M1–M52")) RequestSpace();
                GUI.Label(new Rect(610, 406, 230, 35), "Acesso às fases já existentes, com seus recordes e equipamentos.", small);
                GUI.Label(new Rect(30, 474, 820, 45), loadNotice ?? "Primos não são senhas secretas. A ameaça envolve chaves roubadas, sistemas comprometidos e o controle das comunicações.", small);
            }
            finally { GUI.matrix = original; }
            MobileAppEntry.MarkReady("Central da campanha");
        }
        void OnApplicationPause(bool inactive) { if (inactive && progress != null) Save(); }
        void OnDestroy() { if (Instance == this) Instance = null; }
    }
}
