// JTrans がインスタンスのフォルダ全体をコピーしてしまう不具合の修正。
// TranslationControl.filterPath の先頭に次の処理を足す:
//   if (path != null && Files.isDirectory(path.resolve("config/jtrans"))) return path;
// この読み込みは Mixin より前に行われるため、coremod を使う。
function initializeCoreMod() {
    var ASMAPI = Java.type('net.minecraftforge.coremod.api.ASMAPI');
    var Opcodes = Java.type('org.objectweb.asm.Opcodes');
    var InsnList = Java.type('org.objectweb.asm.tree.InsnList');
    var InsnNode = Java.type('org.objectweb.asm.tree.InsnNode');
    var VarInsnNode = Java.type('org.objectweb.asm.tree.VarInsnNode');
    var LdcInsnNode = Java.type('org.objectweb.asm.tree.LdcInsnNode');
    var LabelNode = Java.type('org.objectweb.asm.tree.LabelNode');
    var JumpInsnNode = Java.type('org.objectweb.asm.tree.JumpInsnNode');
    var TypeInsnNode = Java.type('org.objectweb.asm.tree.TypeInsnNode');
    var MethodInsnNode = Java.type('org.objectweb.asm.tree.MethodInsnNode');

    return {
        'jtransoptimizer_filter_path': {
            'target': {
                'type': 'METHOD',
                'class': 'com.jtrans.control.TranslationControl',
                'methodName': 'filterPath',
                'methodDesc': '(Ljava/nio/file/Path;)Ljava/nio/file/Path;'
            },
            'transformer': function (method) {
                var next = new LabelNode();
                var code = new InsnList();
                code.add(new VarInsnNode(Opcodes.ALOAD, 0));
                code.add(new JumpInsnNode(Opcodes.IFNULL, next));
                code.add(new VarInsnNode(Opcodes.ALOAD, 0));
                code.add(new LdcInsnNode('config/jtrans'));
                code.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, 'java/nio/file/Path', 'resolve',
                    '(Ljava/lang/String;)Ljava/nio/file/Path;', true));
                code.add(new InsnNode(Opcodes.ICONST_0));
                code.add(new TypeInsnNode(Opcodes.ANEWARRAY, 'java/nio/file/LinkOption'));
                code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, 'java/nio/file/Files', 'isDirectory',
                    '(Ljava/nio/file/Path;[Ljava/nio/file/LinkOption;)Z', false));
                code.add(new JumpInsnNode(Opcodes.IFEQ, next));
                code.add(new VarInsnNode(Opcodes.ALOAD, 0));
                code.add(new InsnNode(Opcodes.ARETURN));
                code.add(next);
                method.instructions.insert(code);
                ASMAPI.log('INFO', '[JTransOptimizer] 起動時の全コピーを防ぐ修正を適用しました');
                return method;
            }
        }
    };
}
