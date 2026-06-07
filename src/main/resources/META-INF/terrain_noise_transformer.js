/*
 * BicBiomeCraft Terrain Noise Transformer
 *
 * Forge JS coremod that patches OverworldChunkGenerator.func_222549_a to
 * inject BicTerrainNoise-based terrain height variation for ParameterizedBiome.
 *
 * Two surgical changes to func_222549_a (the biome depth/scale noise sampling method):
 *   1. Inject setupForColumn(seed, noiseX, noiseZ) at method HEAD
 *   2. Replace all Biome.getDepth()/getScale() calls with hookGetDepth()/hookGetScale()
 *
 * All other vanilla logic (amplified boost, parabolic weights, depth noise offset,
 * the 5x5 biome sampling grid) is preserved byte-for-byte.
 *
 * MIGRATION: This coremod is only needed for Forge 1.14.4 (which doesn't bundle Mixin).
 * On 1.16+, convert to a proper @Mixin with @Redirect. See TerrainNoiseHook.java for details.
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

                ASMAPI.log('INFO', '[BicBiomeCraft] Patching OverworldChunkGenerator.func_222549_a for terrain noise injection');
                ASMAPI.log('DEBUG', '[BicBiomeCraft] Mapped names: seed={}, getDepth={}, getScale={}', seedField, getDepthName, getScaleName);

                // ---------------------------------------------------------------
                // Step 1: Inject setupForColumn(this.seed, noiseX, noiseZ) at HEAD
                // ---------------------------------------------------------------
                // func_222549_a signature: (int noiseX, int noiseZ) -> double[]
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
                // InsnList.insertBefore(node, list) is unambiguous -- it puts our
                // setup code before any existing bytecode in the method.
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
                        // Use .equals() for Java string comparison (Nashorn === may not work on Java Strings)
                        if (biomeClass.equals(insn.owner) && getDepthName.equals(insn.name) && '()F'.equals(insn.desc)) {
                            // Replace: INVOKEVIRTUAL Biome.getDepth()F
                            //    with: INVOKESTATIC TerrainNoiseHook.hookGetDepth(Biome)F
                            // The stack already has the Biome reference (was the receiver for invokevirtual)
                            var replacement = new MethodInsnNode(Opcodes.INVOKESTATIC,
                                hookClass, 'hookGetDepth',
                                '(L' + biomeClass + ';)F', false);
                            instructions.set(insn, replacement);
                            depthReplaced++;
                        }
                        else if (biomeClass.equals(insn.owner) && getScaleName.equals(insn.name) && '()F'.equals(insn.desc)) {
                            // Replace: INVOKEVIRTUAL Biome.getScale()F
                            //    with: INVOKESTATIC TerrainNoiseHook.hookGetScale(Biome)F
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

                // Verify expected counts: 3 getDepth + 1 getScale in vanilla func_222549_a
                if (depthReplaced !== 3 || scaleReplaced !== 1) {
                    ASMAPI.log('WARN', '[BicBiomeCraft] UNEXPECTED call count! Expected 3 getDepth + 1 getScale, got {} + {}. '
                        + 'Another mod may have modified OverworldChunkGenerator.func_222549_a.',
                        depthReplaced, scaleReplaced);
                }

                return methodNode;
            }
        }
    };
}
