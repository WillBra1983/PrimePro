using UnityEngine;

namespace PrimePro.Space3D
{
    public sealed partial class SectorFlight
    {
        Material forgedSkin, forgedEdge, ceramicSkin;

        void SetupAirframe()
        {
            forgedSkin = AirframePaint(new Color(.115f, .132f, .143f), .54f);
            forgedEdge = AirframePaint(new Color(.28f, .30f, .30f), .74f);
            ceramicSkin = AirframePaint(new Color(.11f, .129f, .119f), .24f);
        }

        Material AirframePaint(Color tint, float gloss)
        {
            var shader = Resources.Load<Shader>("CabinAlloy");
            if (shader == null) return Paint(tint.r, tint.g, tint.b, .35f);
            var coating = new Material(shader) { color = tint };
            coating.SetFloat("_Polish", gloss);
            return coating;
        }

        void BuildAirframe(Transform view)
        {
            var nose = Anchor("Proa da nave", pilot, Vector3.up * .17f);
            Loft("Blindagem frontal", nose, ceramicSkin, new[] {
                new Vector3(1.54f, -.99f, 1.55f), new Vector3(1.40f, -.84f, 2.32f),
                new Vector3(.99f, -.85f, 3.24f), new Vector3(.50f, -.97f, 4.56f),
                new Vector3(.21f, -1.02f, 5.34f), new Vector3(.13f, -1.02f, 5.54f)
            }, .19f);
            Loft("Carenagem do sensor", nose, forgedSkin, new[] {
                new Vector3(.34f, -.72f, 2.40f), new Vector3(.46f, -.64f, 3.12f),
                new Vector3(.30f, -.70f, 4.27f), new Vector3(.17f, -.87f, 5.2f)
            }, .108f);
            Beam(nose, new Vector3(-.13f, -.96f, 5.46f), new Vector3(.13f, -.96f, 5.46f),
                .027f, .025f, engineHot);

            var crown = Anchor("Estrutura da cabine", view, Vector3.zero);
            for (int side = -1; side <= 1; side += 2)
            {
                var corner = new Vector3(side * 1.72f, .78f, 1.64f);
                var knee = new Vector3(side * 1.38f, -.33f, 1.58f);
                var sill = new Vector3(side * 1.53f, -.62f, 1.43f);
                var brow = new Vector3(side * .48f, .89f, 1.60f);
                Beam(crown, sill, knee, .154f, .145f, forgedSkin);
                Beam(crown, knee, corner, .126f, .115f, forgedSkin);
                Beam(crown, corner, brow, .161f, .15f, forgedSkin);
                Beam(crown, brow, new Vector3(0, .89f, 1.60f), .151f, .142f, forgedSkin);
                Beam(crown, corner + new Vector3(-side * .056f, -.052f, -.05f),
                    knee + new Vector3(-side * .056f, .052f, -.05f), .026f, .018f, forgedEdge);
                Beam(crown, sill, new Vector3(side * .28f, -.65f, 1.67f), .058f, .039f, forgedEdge);
                Beam(crown, new Vector3(side * .72f, -.651f, 1.54f), new Vector3(side * 1.03f, -.641f, 1.53f),
                    .024f, .022f, engineHot);
                for (int i = 0; i < 5; i++)
                {
                    float f = .20f + i * .135f;
                    Vector3 clip = Vector3.Lerp(knee, corner, f) + new Vector3(-side * .025f, 0, -.076f);
                    Shape(PrimitiveType.Cube, crown, clip, new Vector3(.038f, .050f, .025f), i == 1 ? engineHot : forgedEdge);
                }
                Beam(nose, new Vector3(side * 1.12f, -.72f, 2.48f),
                    new Vector3(side * .49f, -.81f, 4.44f), .066f, .048f, forgedEdge);
                for (int i = 0; i < 4; i++)
                {
                    var vent = Shape(PrimitiveType.Cube, nose,
                        new Vector3(side * (.71f - i * .045f), -.716f - i * .027f, 3.09f + i * .20f),
                        new Vector3(.26f, .032f, .061f), forgedSkin);
                    vent.transform.localRotation = Quaternion.Euler(0, side * -24f, side * -8f);
                }
                Shape(PrimitiveType.Cube, nose, new Vector3(side * .26f, -.62f, 3.37f),
                    new Vector3(.031f, .019f, .37f), side < 0 ? orange : cyan);
            }
        }
    }
}
