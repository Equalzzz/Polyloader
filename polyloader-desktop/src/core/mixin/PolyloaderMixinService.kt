package org.im.polyloader.core.mixin

import org.im.polyloader.core.Polyloader
import org.im.polyloader.core.utils.debug
import org.spongepowered.asm.launch.platform.container.ContainerHandleVirtual
import org.spongepowered.asm.launch.platform.container.IContainerHandle
import org.spongepowered.asm.mixin.MixinEnvironment
import org.spongepowered.asm.service.*
import org.spongepowered.asm.util.IConsumer
import java.io.InputStream
import java.util.*

class PolyloaderMixinService : MixinServiceAbstract() {
    private val containerHandle = ContainerHandleVirtual(name)
    private val bytecodeProvider = PolyloaderClassBytecodeProvider()
    override fun getName() = "Polyloader-Mixin"

    override fun isValid() = true

    // for some reason it ISN'T used
    override fun getClassProvider(): IClassProvider =
        TODO("getClassProvider() is not yet implemented")

    override fun getBytecodeProvider(): IClassBytecodeProvider = bytecodeProvider

    override fun getTransformerProvider(): ITransformerProvider? = null

    override fun getClassTracker(): IClassTracker? = null

    override fun getAuditTrail(): IMixinAuditTrail? = null

    // Useless thing, but it is required to be non-null
    override fun getPlatformAgents(): Collection<String> = Collections.emptyList()

    // Container for mixins, as they aren't stored physically
    override fun getPrimaryContainer(): IContainerHandle = containerHandle

    // todo: check if similar mixin paths cause errors
    override fun getResourceAsStream(name: String): InputStream {
        debug("Pending resource for $name", true)
        val stream = Polyloader.classLoader.getResourceAsStream(name)
        return stream
    }

    // Here we steal phase consumer from evil mixin ecosystem to change a phase a bit later
    private lateinit var phaseConsumer : IConsumer<MixinEnvironment.Phase?>

    @Suppress("DEPRECATION")
    @Deprecated("Deprecated in Java")
    override fun wire(phase: MixinEnvironment.Phase?, phaseConsumer: IConsumer<MixinEnvironment.Phase?>?) {
        this.phaseConsumer = phaseConsumer!!
        super.wire(phase, phaseConsumer)
    }

    // Here we USE that phase consumer to actually change the phase to DEFAULT
    fun onGameStart() {
        phaseConsumer.accept(MixinEnvironment.Phase.DEFAULT)
    }
}