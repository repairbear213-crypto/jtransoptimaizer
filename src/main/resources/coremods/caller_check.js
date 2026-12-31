// TranslationControl の呼び出し元判定の先頭に、記憶つきの判定を足す。
// 戻り値が -1 の場合は、本体の処理をそのまま実行する。
// TranslationControl は Mixin より先に読み込まれるため、coremod を使う。
function initializeCoreMod() {
    var ASMAPI = Java.type('net.minecraftforge.coremod.api.ASMAPI');
    var Opcodes = Java.type('org.objectweb.asm.Opcodes');
    var InsnList = Java.type('org.objectweb.asm.tree.InsnList');
    var InsnNode = Java.type('org.objectweb.asm.tree.InsnNode');
    var VarInsnNode = Java.type('org.objectweb.asm.tree.VarInsnNode');
    var LabelNode = Java.type('org.objectweb.asm.tree.LabelNode');
    var JumpInsnNode = Java.type('org.objectweb.asm.tree.JumpInsnNode');
    var MethodInsnNode = Java.type('org.objectweb.asm.tree.MethodInsnNode');
    var CHECK = 'com/repair/jtransoptimizer/core/CallerCheck';

    function hook(name, desc, args, checkName, checkDesc) {
        return {
            'target': {
                'type': 'METHOD',
                'class': 'com.jtrans.control.TranslationControl',
                'methodName': name,
                'methodDesc': desc
            },
            'transformer': function (method) {
                var original = new LabelNode();
                var code = new InsnList();
                for (var i = 0; i < args; i++) {
                    code.add(new VarInsnNode(Opcodes.ALOAD, i));
                }
                code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, CHECK, checkName, checkDesc, false));
                code.add(new InsnNode(Opcodes.DUP));
                code.add(new JumpInsnNode(Opcodes.IFLT, original));
                code.add(new InsnNode(Opcodes.IRETURN));
                code.add(original);
                code.add(new InsnNode(Opcodes.POP));
                method.instructions.insert(code);
                ASMAPI.log('INFO', '[JTransOptimizer] 呼び出し元の判定を高速化しました: ' + name);
                return method;
            }
        };
    }

    return {
        'jtransoptimizer_allow_callers': hook('allowCallers', '(Ljava/lang/Iterable;)Z', 1,
            'tryAllowCallers', '(Ljava/lang/Iterable;)I'),
        'jtransoptimizer_should_translate': hook('shouldTranslate', '(Ljava/lang/String;Ljava/lang/String;)Z', 2,
            'tryShouldTranslate', '(Ljava/lang/String;Ljava/lang/String;)I')
    };
}
