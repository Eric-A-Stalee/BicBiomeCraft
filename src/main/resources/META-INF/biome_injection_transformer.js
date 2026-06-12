/*
 * BicBiomeCraft Biome Injection Transformer
 *
 * Forge JS coremod that patches OverworldBiomeBuilder.addBiomes(Consumer) to call
 * BiomeInjectionHook.injectBiomes() at the method tail, injecting our biomes with
 * proper climate parameters into the MultiNoiseBiomeSource.
 *
 * Why: Forge 1.18.2 (40.x) BiomeManager.addBiome() populates a list that nothing
 * reads. OverworldBiomeBuilder.addBiomes() only knows about vanilla biomes. This
 * coremod inserts our injection call just before the final RETURN instruction.
 */
function initializeCoreMod() {
    return {
        'biome_injection_hook': {
            'target': {
                'type': 'METHOD',
                'class': 'net.minecraft.world.level.biome.OverworldBiomeBuilder',
                'methodName': 'm_187175_',
                'methodDesc': '(Ljava/util/function/Consumer;)V'
            },
            'transformer': function(methodNode) {
                var ASMAPI = Java.type('net.minecraftforge.coremod.api.ASMAPI');
                var Opcodes = Java.type('org.objectweb.asm.Opcodes');
                var InsnList = Java.type('org.objectweb.asm.tree.InsnList');
                var VarInsnNode = Java.type('org.objectweb.asm.tree.VarInsnNode');
                var MethodInsnNode = Java.type('org.objectweb.asm.tree.MethodInsnNode');

                ASMAPI.log('INFO', '[BicBiomeCraft] Patching OverworldBiomeBuilder.addBiomes for biome injection');

                var hookClass = 'com/bicbiomecraft/impl/BiomeInjectionHook';

                var instructions = methodNode.instructions;
                var lastReturn = null;
                var iter = instructions.iterator();
                while (iter.hasNext()) {
                    var insn = iter.next();
                    if (insn.getOpcode() === Opcodes.RETURN) {
                        lastReturn = insn;
                    }
                }

                if (lastReturn === null) {
                    ASMAPI.log('ERROR', '[BicBiomeCraft] Could not find RETURN instruction in OverworldBiomeBuilder.addBiomes!');
                    return methodNode;
                }

                var inject = new InsnList();
                inject.add(new VarInsnNode(Opcodes.ALOAD, 1));
                inject.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                    hookClass, 'injectBiomes',
                    '(Ljava/util/function/Consumer;)V', false));

                instructions.insertBefore(lastReturn, inject);

                ASMAPI.log('INFO', '[BicBiomeCraft] Biome injection hook applied to OverworldBiomeBuilder.addBiomes');

                return methodNode;
            }
        }
    };
}
