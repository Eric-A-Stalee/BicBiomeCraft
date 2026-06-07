/*
 * BicBiomeCraft Terrain Noise Transformer
 *
 * Forge JS coremod that patches OverworldChunkGenerator.getBiomeNoiseColumn
 * (SRG: func_222549_a) to inject BicTerrainNoise-based terrain height variation
 * for ParameterizedBiome.
 *
 * Two surgical changes to getBiomeNoiseColumn (the biome depth/scale noise sampling method):
 *   1. Inject setupForColumn(seed, noiseX, noiseZ) at method HEAD
 *   2. Replace all Biome.getDepth()/getScale() calls with hookGetDepth()/hookGetScale()
 *
 * All other vanilla logic (amplified boost, parabolic weights, depth noise offset,
 * the 5x5 biome sampling grid) is preserved byte-for-byte.
 *
 * 1.15.2 NOTES:
 * - getBiomeNoiseColumn is defined abstract in NoiseChunkGenerator, overridden in
 *   OverworldChunkGenerator. We target the OverworldChunkGenerator override.
 * - SRG names are identical to 1.14.4: func_222549_a, func_185355_j, func_185360_m
 * - ChunkGenerator.seed field: field_222541_b (same as 1.14.4)
 */
function initializeCoreMod() {
    return {
        'terrain_noise_hook': {
            'target': {
                'type': 'METHOD',
                'class': 'net.minecraft.world.gen.OverworldChunkGenerator',
                'methodName': 'func_222549_a',
                'methodDesc': '(II)[D'
            },
            'transformer': function(methodNode) {
                var ASMAPI = Java.type('net.minecraftforge.coremod.api.ASMAPI');
                var Opcodes = Java.type('org.objectweb.asm.Opcodes');
                var InsnList = Java.type('org.objectweb.asm.tree.InsnList');
                var VarInsnNode = Java.type('org.objectweb.asm.tree.VarInsnNode');
                var FieldInsnNode = Java.type('org.objectweb.asm.tree.FieldInsnNode');
                var MethodInsnNode = Java.type('org.objectweb.asm.tree.MethodInsnNode');

                var hookClass = 'com/bicbiomecraft/impl/TerrainNoiseHook';
                var biomeClass = 'net/minecraft/world/biome/Biome';
                var chunkGenClass = 'net/minecraft/world/gen/ChunkGenerator';

                // Map field/method names: SRG at runtime, MCP in dev
                var seedField = ASMAPI.mapField('field_222541_b');   // ChunkGenerator.seed (long)
                var getDepthName = ASMAPI.mapMethod('func_185355_j'); // Biome.getDepth()F
                var getScaleName = ASMAPI.mapMethod('func_185360_m'); // Biome.getScale()F

                ASMAPI.log('INFO', '[BicBiomeCraft] Patching OverworldChunkGenerator.getBiomeNoiseColumn for terrain noise injection');
                ASMAPI.log('DEBUG', '[BicBiomeCraft] Mapped names: seed={}, getDepth={}, getScale={}', seedField, getDepthName, getScaleName);

                // ---------------------------------------------------------------
                // Step 1: Inject setupForColumn(this.seed, noiseX, noiseZ) at HEAD
                // ---------------------------------------------------------------
                // getBiomeNoiseColumn signature: (int noiseX, int noiseZ) -> double[]
                // 'this' is local 0, noiseX is local 1, noiseZ is local 2
                var setupInsns = new InsnList();

                // Push this.seed (long)
                setupInsns.add(new VarInsnNode(Opcodes.ALOAD, 0));               // this
                setupInsns.add(new FieldInsnNode(Opcodes.GETFIELD,               // this.seed
                    chunkGenClass, seedField, 'J'));

                // Push noiseX (int)
                setupInsns.add(new VarInsnNode(Opcodes.ILOAD, 1));               // noiseX

                // Push noiseZ (int)
                setupInsns.add(new VarInsnNode(Opcodes.ILOAD, 2));               // noiseZ

                // Call TerrainNoiseHook.setupForColumn(long, int, int)
                setupInsns.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                    hookClass, 'setupForColumn', '(JII)V', false));

                // Insert before the first real instruction in the method body.
                var firstInsn = methodNode.instructions.getFirst();
                methodNode.instructions.insertBefore(firstInsn, setupInsns);

                // ---------------------------------------------------------------
                // Step 2: Replace all Biome.getDepth() -> TerrainNoiseHook.hookGetDepth(Biome)
                //         Replace all Biome.getScale() -> TerrainNoiseHook.hookGetScale(Biome)
                // ---------------------------------------------------------------
                var instructions = methodNode.instructions;
                var iter = instructions.iterator();
                var depthReplaced = 0;
                var scaleReplaced = 0;

                while (iter.hasNext()) {
                    var insn = iter.next();
                    // Look for INVOKEVIRTUAL Biome.getDepth()F or Biome.getScale()F
                    if (insn.getOpcode() === Opcodes.INVOKEVIRTUAL) {
                        if (biomeClass.equals(insn.owner) && getDepthName.equals(insn.name) && '()F'.equals(insn.desc)) {
                            var replacement = new MethodInsnNode(Opcodes.INVOKESTATIC,
                                hookClass, 'hookGetDepth',
                                '(L' + biomeClass + ';)F', false);
                            instructions.set(insn, replacement);
                            depthReplaced++;
                        }
                        else if (biomeClass.equals(insn.owner) && getScaleName.equals(insn.name) && '()F'.equals(insn.desc)) {
                            var replacement = new MethodInsnNode(Opcodes.INVOKESTATIC,
                                hookClass, 'hookGetScale',
                                '(L' + biomeClass + ';)F', false);
                            instructions.set(insn, replacement);
                            scaleReplaced++;
                        }
                    }
                }

                ASMAPI.log('INFO', '[BicBiomeCraft] Terrain noise hook applied: {} getDepth and {} getScale calls redirected',
                    depthReplaced, scaleReplaced);

                // Verify expected counts: 3 getDepth + 1 getScale in vanilla getBiomeNoiseColumn
                if (depthReplaced !== 3 || scaleReplaced !== 1) {
                    ASMAPI.log('WARN', '[BicBiomeCraft] UNEXPECTED call count! Expected 3 getDepth + 1 getScale, got {} + {}. '
                        + 'Another mod may have modified OverworldChunkGenerator.getBiomeNoiseColumn.',
                        depthReplaced, scaleReplaced);
                }

                return methodNode;
            }
        }
    };
}
