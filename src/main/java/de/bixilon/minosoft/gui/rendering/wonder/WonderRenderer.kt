/*
 * Minosoft
 * Copyright (C) 2026 kingand (added in a fork of Minosoft, Copyright (C) 2020-2026 Moritz Zwerger)
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * This software is not affiliated with Mojang AB, the original developer of Minecraft.
 */

package de.bixilon.minosoft.gui.rendering.wonder

import de.bixilon.kmath.vec.vec3.d.Vec3d
import de.bixilon.kutil.latch.AbstractLatch
import de.bixilon.kutil.observer.DataObserver.Companion.observe
import de.bixilon.kutil.time.TimeUtil.now
import de.bixilon.minosoft.config.key.KeyActions
import de.bixilon.minosoft.config.key.KeyBinding
import de.bixilon.minosoft.config.key.KeyCodes
import de.bixilon.minosoft.data.registries.identified.Namespaces.minosoft
import de.bixilon.minosoft.gui.rendering.RenderContext
import de.bixilon.minosoft.gui.rendering.renderer.renderer.AsyncRenderer
import de.bixilon.minosoft.gui.rendering.renderer.renderer.RendererBuilder
import de.bixilon.minosoft.gui.rendering.renderer.renderer.world.LayerSettings
import de.bixilon.minosoft.gui.rendering.renderer.renderer.world.WorldRenderer
import de.bixilon.minosoft.gui.rendering.system.base.layer.RenderLayer
import de.bixilon.minosoft.gui.rendering.system.base.settings.RenderSettings
import de.bixilon.minosoft.gui.rendering.util.mesh.Mesh
import de.bixilon.minosoft.gui.rendering.util.mesh.MeshStates
import de.bixilon.minosoft.gui.rendering.wonder.draw.WonderCanvas
import de.bixilon.minosoft.protocol.network.session.play.PlaySession
import kotlin.time.DurationUnit

/**
 * Shows small surprises while playing. Everything is client side, the server does not know anything about it.
 * See doc/Wonders.md
 */
class WonderRenderer(
    private val session: PlaySession,
    override val context: RenderContext,
) : WorldRenderer, AsyncRenderer {
    override val layers = LayerSettings()
    private val profile = session.profiles.rendering.wonder
    val stage = SessionWonderStage(context)
    private val schedule = WonderSchedule(stage.random, stage.superpowers) {
        val min = profile.minPause.toFloat()
        min..maxOf(min, profile.maxPause.toFloat())
    }
    private val director = WonderDirector(stage, schedule)

    private var time = now()
    private var mesh: Mesh? = null

    @Volatile
    private var summon = false

    @Volatile
    private var rainStopped = false

    override fun registerLayers() {
        layers.register(WonderLayer, context.shaders.genericColorShader, this::draw) { mesh == null }
    }

    override fun init(latch: AbstractLatch) {
        stage.init()

        context.input.bindings.register(SUMMON, KeyBinding(
            KeyActions.PRESS to setOf(KeyCodes.KEY_F7),
        )) { summon = true }

        var raining = session.world.weather.raining
        session.world::weather.observe(this) {
            if (raining && !it.raining) rainStopped = true
            raining = it.raining
        }
    }

    override fun prePrepareDraw() {
        mesh?.let { if (it.state == MeshStates.LOADED) it.unload() else it.drop() }
        mesh = null
    }

    override fun prepareDrawAsync() {
        val now = now()
        val delta = (now - time).toDouble(DurationUnit.SECONDS).toFloat().coerceAtMost(MAX_DELTA)
        time = now

        if (!profile.enabled) {
            director.stop()
            stage.sparkles.clear()
            return
        }
        if (rainStopped) {
            rainStopped = false
            schedule.request(WonderTypes.RAINBOW)
        }
        if (summon) {
            summon = false
            director.summon()
        }
        director.update(delta)

        val mesh = WonderMeshBuilder(context)
        director.draw(WonderCanvas(Vec3d(context.camera.offset.offset), stage::getLight, mesh))
        if (mesh.isEmpty) return
        this.mesh = mesh.bake()
    }

    override fun postPrepareDraw() {
        mesh?.load()
    }

    private fun draw() {
        mesh?.draw()
    }

    private object WonderLayer : RenderLayer {
        override val settings = RenderSettings(faceCulling = false)
        override val priority get() = 500
    }

    companion object : RendererBuilder<WonderRenderer> {
        private val SUMMON = minosoft("summon_wonder")
        private const val MAX_DELTA = 0.1f // don't skip parts after lags

        override fun build(session: PlaySession, context: RenderContext) = WonderRenderer(session, context)
    }
}
