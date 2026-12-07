using System;
using UnityEditor;
using UnityEngine;
namespace PrimePro.Manhattan
{
    public static class AuthoredCarInspection
    {
        public static void Run()
        {
            var prefab=Resources.Load<GameObject>("Vehicles/PrimeConcept");
            if(!prefab)throw new Exception("Authored car prefab did not import");
            var car=UnityEngine.Object.Instantiate(prefab);
            var renderers=car.GetComponentsInChildren<Renderer>();var bounds=renderers[0].bounds;
            foreach(var r in renderers)bounds.Encapsulate(r.bounds);
            Debug.Log("AUTHORED CAR bounds="+bounds+" renderers="+renderers.Length);
            foreach(var r in renderers)
                if(r.name.Contains("Steering")||r.name.Contains("Seats")||r.name.Contains("Windshield")||r.name.Contains("Wheel"))
                    Debug.Log("AUTHORED PART "+r.name+" bounds="+r.bounds+" local="+r.transform.localPosition);
            UnityEngine.Object.DestroyImmediate(car);
        }
    }
}
