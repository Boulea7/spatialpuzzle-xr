/*
 * SPATIALPUZZLE-VENDOR — vendored pure-Kotlin plane registration kernel (WP9).
 *
 * Source: tracing-table-xr (read-only reference repo), file
 *   app/src/main/kotlin/dev/spacepro/tracing/TraceGeometry.kt
 * at git HEAD 6223af34aed4cf79429edf750eaa26dbd5cac621 (clean tree at task time).
 *
 * Changes for SpatialPuzzle: package renamed to
 * io.github.boulea7.spatialpuzzle.mr.vendored.tracing; imports repointed to
 * the vendored measure package; the Chinese diagnostic strings returned by
 * PaperRegistration were translated to English (all product copy lives in the
 * bilingual PuzzleStrings table; the deferred MR Stage will map these kernel
 * diagnostics to PuzzleStrings keys). Geometry logic unchanged.
 * License: MIT, Copyright (c) 2026 Boulea7.
 * Attribution record: THIRD_PARTY_NOTICES.md section 6.
 */

package io.github.boulea7.spatialpuzzle.mr.vendored.tracing

import io.github.boulea7.spatialpuzzle.mr.vendored.measure.PlanePatch
import io.github.boulea7.spatialpuzzle.mr.vendored.measure.SurfaceHit
import io.github.boulea7.spatialpuzzle.mr.vendored.measure.V3
import io.github.boulea7.spatialpuzzle.mr.vendored.measure.distanceMeters
import io.github.boulea7.spatialpuzzle.mr.vendored.measure.nearestSurfaceHit
import kotlin.math.abs
import kotlin.math.sqrt

data class PaperFrame(
    val center: V3,
    val right: V3,
    val up: V3,
    val normal: V3,
    val width: Float,
    val height: Float,
)

private const val MinEdgeM = 0.02f
private const val MaxEdgeM = 3f
private const val MaxPoseAgeMs = 300L

internal fun isFreshPose(observedAt: Long?, now: Long): Boolean =
    observedAt != null && observedAt >= 0L && now >= observedAt && now - observedAt <= MaxPoseAgeMs

internal fun surfaceMoved(baseline: List<V3>, current: List<V3>): Boolean =
    baseline.size != current.size || current.indices.any { distanceMeters(baseline[it], current[it]) !in 0f..0.001f }

internal fun coversPoint(point: V3, triangles: List<PlanePatch>): Boolean {
    val vertices = triangles.firstOrNull()?.vertices ?: return false
    if (vertices.size < 3) return false
    val (a, b, c) = vertices
    val cross = (b - a).cross(c - a)
    val magnitude = sqrt(cross.dot(cross))
    if (!magnitude.isFinite() || magnitude <= 1e-6f) return false
    val normal = cross * (1f / magnitude)
    val hit = nearestSurfaceHit(point + normal * 0.005f, normal * -1f, triangles, 0.010f)
    return hit != null && distanceMeters(hit.point, point) <= 0.001f
}

internal data class PaperRegistration(
    val anchorId: String? = null,
    val marks: List<V3> = emptyList(),
    val frame: PaperFrame? = null,
    val error: String? = null,
) {
    fun add(hit: SurfaceHit): PaperRegistration {
        if (frame != null) return copy(error = "Paper frame already registered; pick another plane to retry")
        if (hit.id.isBlank() || !hit.point.finite() || !hit.distanceM.isFinite() || hit.distanceM <= 0f) {
            return copy(error = "No valid surface detected")
        }
        if (anchorId != null && hit.id != anchorId) return copy(error = "Pick both corners on the same plane")
        if (marks.isEmpty()) return PaperRegistration(hit.id, listOf(hit.point))

        val fromFirst = hit.point - marks.first()
        val span = sqrt(fromFirst.dot(fromFirst))
        if (span !in MinEdgeM..MaxEdgeM) return copy(error = "Corner distance must be between 2 cm and 3 m")
        if (marks.size == 1) return copy(marks = marks + hit.point, error = null)

        val width = distanceMeters(marks[0], marks[1])
        val right = (marks[1] - marks[0]) * (1f / width)
        val skew = fromFirst.dot(right)
        // Discard small aiming errors along the top edge. Larger errors mean a different corner was marked.
        if (abs(skew) > span * 0.42f) return copy(error = "Aim at the lower-left corner so the two edges are nearly perpendicular")
        val downEdge = fromFirst - right * skew
        val height = sqrt(downEdge.dot(downEdge))
        if (height !in MinEdgeM..MaxEdgeM) return copy(error = "Paper height must be between 2 cm and 3 m")
        val up = downEdge * (-1f / height)
        val paper = PaperFrame(
            center = marks[0] + right * (width / 2f) - up * (height / 2f),
            right = right,
            up = up,
            normal = right.cross(up),
            width = width,
            height = height,
        )
        return copy(marks = marks + hit.point, frame = paper, error = null)
    }

    fun withoutAnchor(id: String): PaperRegistration = if (id == anchorId) PaperRegistration() else this
}

internal fun V3.finite(): Boolean = x.isFinite() && y.isFinite() && z.isFinite()
internal operator fun V3.plus(b: V3) = V3(x + b.x, y + b.y, z + b.z)
internal operator fun V3.minus(b: V3) = V3(x - b.x, y - b.y, z - b.z)
internal operator fun V3.times(scale: Float) = V3(x * scale, y * scale, z * scale)
internal fun V3.dot(b: V3) = x * b.x + y * b.y + z * b.z
internal fun V3.cross(b: V3) = V3(y * b.z - z * b.y, z * b.x - x * b.z, x * b.y - y * b.x)
