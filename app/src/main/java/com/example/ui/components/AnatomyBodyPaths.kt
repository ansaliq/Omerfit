package com.example.ui.components

import android.graphics.Path as AndroidPath
import android.graphics.RectF
import android.graphics.Region
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asComposePath
import com.example.data.model.AnatomicalMuscle
import com.example.data.model.BodyViewSide

internal const val ANATOMY_CANONICAL_WIDTH = 300f
internal const val ANATOMY_CANONICAL_HEIGHT = 560f
private const val MIRROR_CX = 150f

internal data class MuscleShapeSet(
    val muscle: AnatomicalMuscle,
    val paths: List<Path>,
    val androidPaths: List<AndroidPath>,
    val anchor: Offset,
    val labelOnLeft: Boolean,
    val labelY: Float
)

internal data class BodyAnatomyGeometry(
    val side: BodyViewSide,
    val baseSilhouette: List<Path>,
    val muscles: List<MuscleShapeSet>,
    val anatomicalLines: List<Path>
)

private fun mirrorX(x: Float): Float = (MIRROR_CX * 2f) - x

private class SymPathBuilder(private val mirrored: Boolean) {
    val path = AndroidPath()

    private fun tx(x: Float): Float = if (mirrored) mirrorX(x) else x

    fun moveTo(x: Float, y: Float) {
        path.moveTo(tx(x), y)
    }

    fun lineTo(x: Float, y: Float) {
        path.lineTo(tx(x), y)
    }

    fun quadTo(x1: Float, y1: Float, x2: Float, y2: Float) {
        path.quadTo(tx(x1), y1, tx(x2), y2)
    }

    fun cubicTo(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) {
        path.cubicTo(tx(x1), y1, tx(x2), y2, tx(x3), y3)
    }

    fun close() {
        path.close()
    }
}

private fun bilateral(block: SymPathBuilder.() -> Unit): Pair<List<Path>, List<AndroidPath>> {
    val left = SymPathBuilder(false).apply(block).path
    val right = SymPathBuilder(true).apply(block).path
    return listOf(left.asComposePath(), right.asComposePath()) to listOf(left, right)
}

private fun single(block: SymPathBuilder.() -> Unit): Pair<List<Path>, List<AndroidPath>> {
    val p = SymPathBuilder(false).apply(block).path
    return listOf(p.asComposePath()) to listOf(p)
}

private fun line(block: SymPathBuilder.() -> Unit): List<Path> {
    val left = SymPathBuilder(false).apply(block).path
    val right = SymPathBuilder(true).apply(block).path
    return listOf(left.asComposePath(), right.asComposePath())
}

private fun centerLine(block: SymPathBuilder.() -> Unit): List<Path> {
    return listOf(SymPathBuilder(false).apply(block).path.asComposePath())
}

internal object AnatomyBodyPaths {

    val front: BodyAnatomyGeometry by lazy { buildFrontGeometry() }
    val back: BodyAnatomyGeometry by lazy { buildBackGeometry() }

    fun geometryFor(side: BodyViewSide): BodyAnatomyGeometry =
        if (side == BodyViewSide.FRONT) front else back

    fun hitTest(
        geometry: BodyAnatomyGeometry,
        canonicalX: Float,
        canonicalY: Float
    ): AnatomicalMuscle? {
        val px = canonicalX.toInt()
        val py = canonicalY.toInt()
        val clipRegion = Region(0, 0, ANATOMY_CANONICAL_WIDTH.toInt(), ANATOMY_CANONICAL_HEIGHT.toInt())
        val testRegion = Region()

        // Exact polygon test first (reverse order so smaller top-layer muscles win)
        for (shape in geometry.muscles.asReversed()) {
            for (ap in shape.androidPaths) {
                testRegion.setPath(ap, clipRegion)
                if (testRegion.contains(px, py)) {
                    return shape.muscle
                }
            }
        }

        // Tolerance test (radius ~10 canonical units) for easier finger tapping
        val tol = 10f
        var bestMuscle: AnatomicalMuscle? = null
        var bestDistSq = tol * tol
        val bounds = RectF()
        for (shape in geometry.muscles) {
            for (ap in shape.androidPaths) {
                ap.computeBounds(bounds, true)
                val cx = canonicalX.coerceIn(bounds.left, bounds.right)
                val cy = canonicalY.coerceIn(bounds.top, bounds.bottom)
                val dx = canonicalX - cx
                val dy = canonicalY - cy
                val dSq = dx * dx + dy * dy
                if (dSq < bestDistSq) {
                    bestDistSq = dSq
                    bestMuscle = shape.muscle
                }
            }
        }
        return bestMuscle
    }

    private fun buildHeadAndNeckSilhouette(): List<Path> {
        val head = SymPathBuilder(false).apply {
            moveTo(150f, 18f)
            cubicTo(132f, 18f, 127f, 32f, 128f, 46f)
            cubicTo(126f, 52f, 129f, 56f, 131f, 57f)
            cubicTo(132f, 67f, 140f, 75f, 150f, 76f)
            cubicTo(160f, 75f, 168f, 67f, 169f, 57f)
            cubicTo(171f, 56f, 174f, 52f, 172f, 46f)
            cubicTo(173f, 32f, 168f, 18f, 150f, 18f)
            close()
        }.path.asComposePath()

        val neckAndTorso = SymPathBuilder(false).apply {
            moveTo(137f, 72f)
            lineTo(135f, 89f)
            // Trap slope to left shoulder
            cubicTo(122f, 94f, 102f, 97f, 92f, 106f)
            // Outer arm
            cubicTo(79f, 114f, 73f, 132f, 74f, 150f)
            cubicTo(70f, 168f, 66f, 190f, 65f, 206f)
            cubicTo(55f, 224f, 46f, 248f, 43f, 272f)
            // Hand
            cubicTo(38f, 280f, 33f, 294f, 35f, 306f)
            cubicTo(37f, 314f, 45f, 317f, 51f, 312f)
            cubicTo(54f, 304f, 55f, 294f, 56f, 288f)
            cubicTo(60f, 289f, 63f, 285f, 61f, 279f)
            cubicTo(60f, 273f, 58f, 267f, 59f, 261f)
            // Inner forearm & bicep
            cubicTo(69f, 244f, 77f, 222f, 82f, 204f)
            cubicTo(89f, 186f, 95f, 166f, 98f, 152f)
            // Torso side to hip
            cubicTo(100f, 166f, 104f, 186f, 108f, 204f)
            cubicTo(111f, 220f, 111f, 236f, 106f, 254f)
            // Outer left leg
            cubicTo(98f, 284f, 96f, 318f, 103f, 360f)
            cubicTo(105f, 378f, 106f, 396f, 108f, 412f)
            cubicTo(104f, 432f, 102f, 458f, 108f, 488f)
            cubicTo(112f, 504f, 114f, 516f, 113f, 526f)
            // Foot
            cubicTo(106f, 532f, 102f, 540f, 107f, 544f)
            cubicTo(116f, 546f, 128f, 545f, 130f, 539f)
            cubicTo(131f, 532f, 129f, 522f, 130f, 512f)
            // Inner calf
            cubicTo(136f, 492f, 141f, 462f, 138f, 434f)
            cubicTo(135f, 416f, 135f, 398f, 138f, 378f)
            // Inner thigh
            cubicTo(143f, 342f, 145f, 304f, 146f, 284f)
            lineTo(154f, 284f)
            // Right inner thigh
            cubicTo(155f, 304f, 157f, 342f, 162f, 378f)
            cubicTo(165f, 398f, 165f, 416f, 162f, 434f)
            cubicTo(159f, 462f, 164f, 492f, 170f, 512f)
            cubicTo(171f, 522f, 169f, 532f, 170f, 539f)
            cubicTo(172f, 545f, 184f, 546f, 193f, 544f)
            cubicTo(198f, 540f, 194f, 532f, 187f, 526f)
            cubicTo(186f, 516f, 188f, 504f, 192f, 488f)
            cubicTo(198f, 458f, 196f, 432f, 192f, 412f)
            cubicTo(194f, 396f, 195f, 378f, 197f, 360f)
            cubicTo(204f, 318f, 202f, 284f, 194f, 254f)
            cubicTo(189f, 236f, 189f, 220f, 192f, 204f)
            cubicTo(196f, 186f, 200f, 166f, 202f, 152f)
            cubicTo(205f, 166f, 211f, 186f, 218f, 204f)
            cubicTo(223f, 222f, 231f, 244f, 241f, 261f)
            cubicTo(242f, 267f, 240f, 273f, 239f, 279f)
            cubicTo(237f, 285f, 240f, 289f, 244f, 288f)
            cubicTo(245f, 294f, 246f, 304f, 249f, 312f)
            cubicTo(255f, 317f, 263f, 314f, 265f, 306f)
            cubicTo(267f, 294f, 262f, 280f, 257f, 272f)
            cubicTo(254f, 248f, 245f, 224f, 235f, 206f)
            cubicTo(234f, 190f, 230f, 168f, 226f, 150f)
            cubicTo(227f, 132f, 221f, 114f, 208f, 106f)
            cubicTo(198f, 97f, 178f, 94f, 165f, 89f)
            lineTo(163f, 72f)
            close()
        }.path.asComposePath()

        return listOf(head, neckAndTorso)
    }

    private fun buildFrontGeometry(): BodyAnatomyGeometry {
        val base = buildHeadAndNeckSilhouette()

        // CHEST (Pectoralis Major)
        val (chestP, chestA) = bilateral {
            moveTo(148f, 112f)
            cubicTo(136f, 108f, 116f, 107f, 106f, 118f)
            cubicTo(101f, 128f, 102f, 146f, 109f, 158f)
            cubicTo(120f, 164f, 138f, 164f, 148f, 157f)
            lineTo(148f, 112f)
            close()
        }

        // FRONT SHOULDERS (Anterior Deltoid)
        val (frontShP, frontShA) = bilateral {
            moveTo(109f, 103f)
            cubicTo(100f, 103f, 91f, 110f, 88f, 121f)
            cubicTo(86f, 131f, 90f, 140f, 97f, 144f)
            cubicTo(102f, 136f, 105f, 122f, 109f, 103f)
            close()
        }

        // SIDE SHOULDERS (Lateral Deltoid — outer cap visible from front)
        val (sideShP, sideShA) = bilateral {
            moveTo(96f, 106f)
            cubicTo(84f, 110f, 76f, 122f, 76f, 137f)
            cubicTo(77f, 144f, 81f, 148f, 86f, 146f)
            cubicTo(84f, 136f, 85f, 122f, 90f, 114f)
            cubicTo(93f, 110f, 95f, 108f, 96f, 106f)
            close()
        }

        // BICEPS (Biceps Brachii)
        val (bicepsP, bicepsA) = bilateral {
            moveTo(86f, 149f)
            cubicTo(77f, 152f, 71f, 168f, 69f, 186f)
            cubicTo(68f, 196f, 71f, 203f, 77f, 205f)
            cubicTo(84f, 199f, 90f, 184f, 94f, 167f)
            cubicTo(96f, 158f, 94f, 150f, 86f, 149f)
            close()
        }

        // FOREARMS (Front)
        val (forearmP, forearmA) = bilateral {
            moveTo(74f, 209f)
            cubicTo(66f, 212f, 56f, 232f, 49f, 255f)
            cubicTo(46f, 265f, 47f, 272f, 53f, 273f)
            cubicTo(60f, 267f, 68f, 248f, 76f, 229f)
            cubicTo(80f, 220f, 80f, 211f, 74f, 209f)
            close()
        }

        // ABS (Rectus Abdominis + subtle Obliques combined into one unified selectable core region)
        val (absP, absA) = single {
            // Core rectus + tapered obliques silhouette
            moveTo(132f, 165f)
            lineTo(168f, 165f)
            cubicTo(175f, 174f, 178f, 196f, 176f, 218f)
            cubicTo(173f, 236f, 165f, 256f, 150f, 265f)
            cubicTo(135f, 256f, 127f, 236f, 124f, 218f)
            cubicTo(122f, 196f, 125f, 174f, 132f, 165f)
            close()
        }

        // Add oblique side pads to ABS hit-test and drawing
        val (obliqueP, obliqueA) = bilateral {
            moveTo(111f, 166f)
            cubicTo(118f, 166f, 122f, 168f, 123f, 174f)
            cubicTo(121f, 196f, 122f, 218f, 127f, 238f)
            cubicTo(120f, 235f, 113f, 228f, 110f, 214f)
            cubicTo(107f, 198f, 106f, 180f, 111f, 166f)
            close()
        }

        // QUADRICEPS (Rectus Femoris + Vastus Lateralis/Medialis)
        val (quadsP, quadsA) = bilateral {
            moveTo(109f, 262f)
            cubicTo(102f, 286f, 100f, 322f, 105f, 362f)
            cubicTo(108f, 378f, 113f, 389f, 122f, 392f)
            cubicTo(131f, 390f, 136f, 379f, 139f, 362f)
            cubicTo(143f, 336f, 144f, 304f, 142f, 282f)
            cubicTo(134f, 272f, 122f, 264f, 109f, 262f)
            close()
        }

        // CALVES (Anterior/visible inner-outer gastroc from front)
        val (calvesFrontP, calvesFrontA) = bilateral {
            moveTo(111f, 424f)
            cubicTo(106f, 442f, 106f, 466f, 112f, 492f)
            cubicTo(115f, 502f, 121f, 506f, 126f, 500f)
            cubicTo(132f, 484f, 136f, 460f, 133f, 434f)
            cubicTo(128f, 424f, 119f, 421f, 111f, 424f)
            close()
        }

        val shapes = listOf(
            MuscleShapeSet(AnatomicalMuscle.FRONT_SHOULDERS, frontShP, frontShA, Offset(98f, 122f), labelOnLeft = true, labelY = 110f),
            MuscleShapeSet(AnatomicalMuscle.SIDE_SHOULDERS, sideShP, sideShA, Offset(218f, 126f), labelOnLeft = false, labelY = 118f),
            MuscleShapeSet(AnatomicalMuscle.CHEST, chestP, chestA, Offset(172f, 134f), labelOnLeft = false, labelY = 168f),
            MuscleShapeSet(AnatomicalMuscle.BICEPS, bicepsP, bicepsA, Offset(80f, 178f), labelOnLeft = true, labelY = 178f),
            MuscleShapeSet(AnatomicalMuscle.ABS, absP + obliqueP, absA + obliqueA, Offset(150f, 208f), labelOnLeft = false, labelY = 228f),
            MuscleShapeSet(AnatomicalMuscle.FOREARMS, forearmP, forearmA, Offset(62f, 240f), labelOnLeft = true, labelY = 248f),
            MuscleShapeSet(AnatomicalMuscle.QUADRICEPS, quadsP, quadsA, Offset(122f, 330f), labelOnLeft = true, labelY = 332f),
            MuscleShapeSet(AnatomicalMuscle.CALVES, calvesFrontP, calvesFrontA, Offset(180f, 462f), labelOnLeft = false, labelY = 462f)
        )

        val lines = buildList {
            // Sternum & collarbones
            addAll(line { moveTo(144f, 102f); quadTo(126f, 106f, 108f, 102f) })
            addAll(centerLine { moveTo(150f, 112f); lineTo(150f, 260f) })
            // Abs 6-pack horizontal grooves
            addAll(centerLine { moveTo(131f, 186f); quadTo(150f, 190f, 169f, 186f) })
            addAll(centerLine { moveTo(130f, 208f); quadTo(150f, 212f, 170f, 208f) })
            addAll(centerLine { moveTo(132f, 230f); quadTo(150f, 234f, 168f, 230f) })
            // Quad fiber splits (Rectus Femoris + teardrop)
            addAll(line { moveTo(122f, 276f); cubicTo(120f, 314f, 119f, 344f, 121f, 376f) })
            addAll(line { moveTo(134f, 310f); cubicTo(131f, 340f, 129f, 362f, 127f, 382f) })
            // Knee caps
            addAll(line { moveTo(116f, 403f); quadTo(122f, 396f, 128f, 403f) })
            addAll(line { moveTo(117f, 412f); quadTo(122f, 418f, 127f, 412f) })
            // Pec subtle inner fiber lines
            addAll(line { moveTo(146f, 134f); quadTo(128f, 138f, 112f, 132f) })
            // Subtle neck sternocleidomastoid
            addAll(line { moveTo(141f, 75f); quadTo(144f, 89f, 148f, 100f) })
            // Calf centerline
            addAll(line { moveTo(121f, 434f); cubicTo(120f, 456f, 121f, 478f, 120f, 496f) })
        }

        return BodyAnatomyGeometry(BodyViewSide.FRONT, base, shapes, lines)
    }

    private fun buildBackGeometry(): BodyAnatomyGeometry {
        val base = buildHeadAndNeckSilhouette()

        // UPPER BACK (Trapezius + Rhomboids diamond)
        val (upperBackP, upperBackA) = single {
            moveTo(150f, 84f)
            lineTo(135f, 90f)
            cubicTo(126f, 96f, 116f, 102f, 112f, 110f)
            cubicTo(116f, 128f, 126f, 148f, 140f, 166f)
            lineTo(150f, 174f)
            lineTo(160f, 166f)
            cubicTo(174f, 148f, 184f, 128f, 188f, 110f)
            cubicTo(184f, 102f, 174f, 96f, 165f, 90f)
            close()
        }

        // REAR SHOULDERS (Posterior Deltoid)
        val (rearShP, rearShA) = bilateral {
            moveTo(110f, 107f)
            cubicTo(101f, 108f, 93f, 115f, 90f, 127f)
            cubicTo(89f, 136f, 93f, 144f, 101f, 147f)
            cubicTo(107f, 138f, 111f, 124f, 110f, 107f)
            close()
        }

        // SIDE SHOULDERS (Lateral Deltoid outer edge)
        val (sideShBackP, sideShBackA) = bilateral {
            moveTo(96f, 106f)
            cubicTo(84f, 110f, 76f, 122f, 76f, 137f)
            cubicTo(77f, 144f, 81f, 148f, 86f, 146f)
            cubicTo(85f, 135f, 86f, 121f, 92f, 113f)
            close()
        }

        // LATS (Latissimus Dorsi — classic V-taper wings)
        val (latsP, latsA) = bilateral {
            moveTo(102f, 149f)
            cubicTo(102f, 168f, 107f, 194f, 114f, 214f)
            cubicTo(123f, 218f, 133f, 214f, 137f, 202f)
            cubicTo(136f, 184f, 129f, 164f, 114f, 149f)
            close()
        }

        // LOWER BACK (Erector Spinae / Lumbar)
        val (lowerBackP, lowerBackA) = single {
            moveTo(140f, 174f)
            lineTo(160f, 174f)
            cubicTo(165f, 188f, 168f, 212f, 168f, 232f)
            lineTo(150f, 240f)
            lineTo(132f, 232f)
            cubicTo(132f, 212f, 135f, 188f, 140f, 174f)
            close()
        }

        // TRICEPS (Horseshoe posterior arm)
        val (tricepsP, tricepsA) = bilateral {
            moveTo(86f, 149f)
            cubicTo(77f, 152f, 71f, 169f, 69f, 189f)
            cubicTo(68f, 198f, 71f, 205f, 77f, 207f)
            cubicTo(84f, 202f, 90f, 186f, 94f, 168f)
            cubicTo(96f, 158f, 94f, 150f, 86f, 149f)
            close()
        }

        // FOREARMS (Back)
        val (forearmBackP, forearmBackA) = bilateral {
            moveTo(74f, 209f)
            cubicTo(66f, 212f, 56f, 232f, 49f, 255f)
            cubicTo(46f, 265f, 47f, 272f, 53f, 273f)
            cubicTo(60f, 267f, 68f, 248f, 76f, 229f)
            cubicTo(80f, 220f, 80f, 211f, 74f, 209f)
            close()
        }

        // GLUTES (Gluteus Maximus & Medius)
        val (glutesP, glutesA) = bilateral {
            moveTo(148f, 242f)
            cubicTo(134f, 236f, 118f, 236f, 111f, 249f)
            cubicTo(104f, 264f, 104f, 282f, 112f, 294f)
            cubicTo(123f, 302f, 138f, 300f, 148f, 288f)
            lineTo(148f, 242f)
            close()
        }

        // HAMSTRINGS (Biceps Femoris & Semitendinosus)
        val (hamstringsP, hamstringsA) = bilateral {
            moveTo(110f, 297f)
            cubicTo(103f, 322f, 103f, 356f, 109f, 388f)
            cubicTo(113f, 398f, 122f, 400f, 130f, 394f)
            cubicTo(137f, 376f, 142f, 340f, 142f, 299f)
            cubicTo(131f, 304f, 119f, 303f, 110f, 297f)
            close()
        }

        // CALVES (Gastrocnemius twin heads + Soleus)
        val (calvesBackP, calvesBackA) = bilateral {
            moveTo(110f, 419f)
            cubicTo(104f, 438f, 103f, 462f, 111f, 488f)
            cubicTo(115f, 502f, 118f, 514f, 122f, 516f)
            cubicTo(127f, 514f, 130f, 500f, 133f, 486f)
            cubicTo(138f, 460f, 137f, 436f, 132f, 419f)
            cubicTo(125f, 414f, 116f, 414f, 110f, 419f)
            close()
        }

        val shapes = listOf(
            MuscleShapeSet(AnatomicalMuscle.UPPER_BACK, upperBackP, upperBackA, Offset(150f, 124f), labelOnLeft = true, labelY = 88f),
            MuscleShapeSet(AnatomicalMuscle.REAR_SHOULDERS, rearShP, rearShA, Offset(201f, 126f), labelOnLeft = false, labelY = 118f),
            MuscleShapeSet(AnatomicalMuscle.SIDE_SHOULDERS, sideShBackP, sideShBackA, Offset(82f, 132f), labelOnLeft = true, labelY = 138f),
            MuscleShapeSet(AnatomicalMuscle.TRICEPS, tricepsP, tricepsA, Offset(220f, 178f), labelOnLeft = false, labelY = 172f),
            MuscleShapeSet(AnatomicalMuscle.LATS, latsP, latsA, Offset(118f, 184f), labelOnLeft = true, labelY = 192f),
            MuscleShapeSet(AnatomicalMuscle.LOWER_BACK, lowerBackP, lowerBackA, Offset(150f, 210f), labelOnLeft = false, labelY = 222f),
            MuscleShapeSet(AnatomicalMuscle.FOREARMS, forearmBackP, forearmBackA, Offset(62f, 240f), labelOnLeft = true, labelY = 252f),
            MuscleShapeSet(AnatomicalMuscle.GLUTES, glutesP, glutesA, Offset(174f, 270f), labelOnLeft = false, labelY = 278f),
            MuscleShapeSet(AnatomicalMuscle.HAMSTRINGS, hamstringsP, hamstringsA, Offset(122f, 344f), labelOnLeft = true, labelY = 344f),
            MuscleShapeSet(AnatomicalMuscle.CALVES, calvesBackP, calvesBackA, Offset(179f, 456f), labelOnLeft = false, labelY = 456f)
        )

        val lines = buildList {
            // Spine midline groove
            addAll(centerLine { moveTo(150f, 88f); lineTo(150f, 238f) })
            // Scapula contour lines
            addAll(line { moveTo(137f, 114f); cubicTo(128f, 128f, 126f, 140f, 136f, 152f) })
            // Triceps horseshoe split
            addAll(line { moveTo(86f, 158f); cubicTo(82f, 172f, 81f, 186f, 78f, 198f) })
            // Erector spinae vertical ridges
            addAll(line { moveTo(143f, 182f); cubicTo(140f, 198f, 139f, 214f, 141f, 230f) })
            // Hamstring inner-outer split
            addAll(line { moveTo(122f, 306f); cubicTo(122f, 336f, 121f, 364f, 120f, 388f) })
            // Gastrocnemius twin-head split & Achilles taper
            addAll(line { moveTo(121f, 422f); cubicTo(121f, 444f, 121f, 462f, 122f, 476f) })
            addAll(line { moveTo(114f, 466f); quadTo(121f, 474f, 128f, 466f) })
        }

        return BodyAnatomyGeometry(BodyViewSide.BACK, base, shapes, lines)
    }
}
