using System.Collections.Generic;
using UnityEngine;
namespace PrimePro.Space3D
{
    public static class VehicleCraft
    {
        public static Vector3 Curve(Vector3 a,Vector3 b,Vector3 c,Vector3 d,float t)
            =>.5f*((2*b)+(-a+c)*t+(2*a-5*b+4*c-d)*t*t+(-a+3*b-3*c+d)*t*t*t);
        public static Mesh RoundedBox(Vector3 size,float radius)
        {
            Vector3 h=size*.5f;radius=Mathf.Min(radius,Mathf.Min(h.x,Mathf.Min(h.y,h.z))*.8f);
            Vector3[] normals={Vector3.forward,Vector3.back,Vector3.right,Vector3.left,Vector3.up,Vector3.down};
            Vector3[] us={Vector3.right,Vector3.left,Vector3.back,Vector3.forward,Vector3.right,Vector3.right};
            Vector3[] vs={Vector3.up,Vector3.up,Vector3.up,Vector3.up,Vector3.back,Vector3.forward};
            var vertices=new List<Vector3>();var directions=new List<Vector3>();var triangles=new List<int>();
            foreach(int face in new[]{0,1,2,3,4,5})
            {
                Vector3 normal=normals[face],u=us[face],v=vs[face];int start=vertices.Count;
                float hu=Vector3.Dot(Abs(u),h),hv=Vector3.Dot(Abs(v),h),hn=Vector3.Dot(Abs(normal),h);
                for(int row=0;row<5;row++)for(int col=0;col<5;col++)
                {
                    Vector3 p=normal*hn+u*Coordinate(col,hu,radius)+v*Coordinate(row,hv,radius);
                    Vector3 inner=new Vector3(Mathf.Clamp(p.x,-h.x+radius,h.x-radius),Mathf.Clamp(p.y,-h.y+radius,h.y-radius),Mathf.Clamp(p.z,-h.z+radius,h.z-radius));
                    Vector3 n=(p-inner).normalized;vertices.Add(inner+n*radius);directions.Add(n);
                    if(row==0||col==0)continue;int k=start+(row-1)*5+col-1,nx=start+row*5+col;
                    triangles.AddRange(new[]{k,k+1,nx-1,k+1,nx,nx-1});
                }
            }
            var mesh=new Mesh{name="Manufactured beveled panel"};mesh.SetVertices(vertices);mesh.SetNormals(directions);mesh.SetTriangles(triangles,0);mesh.RecalculateBounds();return mesh;
        }
        static Vector3 Abs(Vector3 p)=>new Vector3(Mathf.Abs(p.x),Mathf.Abs(p.y),Mathf.Abs(p.z));
        static float Coordinate(int i,float half,float r)=>i==0?-half:i==1?-half+r:i==2?0:i==3?half-r:half;
        public static Mesh Loft(string name,Vector3[] sections,float height,int sides=24)
        {
            var vertices=new List<Vector3>();var triangles=new List<int>();int rings=(sections.Length-1)*4+1;
            for(int ring=0;ring<rings;ring++)
            {
                float at=ring/4f;int k=Mathf.Min((int)at,sections.Length-2);float f=at-k;
                Vector3 p=Curve(sections[Mathf.Max(0,k-1)],sections[k],sections[k+1],sections[Mathf.Min(sections.Length-1,k+2)],f);
                for(int i=0;i<sides;i++)
                {
                    float a=i*Mathf.PI*2/sides;
                    vertices.Add(new Vector3(Mathf.Cos(a)*Mathf.Max(.02f,p.x),p.y+Mathf.Sin(a)*height,p.z));
                    if(ring==0)continue;int previous=(ring-1)*sides+i,next=(ring-1)*sides+(i+1)%sides;
                    triangles.AddRange(new[]{previous,next,previous+sides,next,next+sides,previous+sides});
                }
            }
            int front=vertices.Count;vertices.Add(new Vector3(0,sections[0].y,sections[0].z));int back=vertices.Count;var end=sections[sections.Length-1];vertices.Add(new Vector3(0,end.y,end.z));
            for(int i=0;i<sides;i++){int j=(i+1)%sides;triangles.AddRange(new[]{front,j,i,back,(rings-1)*sides+i,(rings-1)*sides+j});}
            var mesh=new Mesh{name=name};mesh.SetVertices(vertices);mesh.SetTriangles(triangles,0);mesh.RecalculateNormals();mesh.RecalculateBounds();return mesh;
        }
    }
}
