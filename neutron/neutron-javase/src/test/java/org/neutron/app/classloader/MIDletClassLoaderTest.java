package org.neutron.app.classloader;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import org.junit.Assert;
import org.junit.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

public class MIDletClassLoaderTest {

	@Test
	public void testClassLoadByParentExtensions() {
		MIDletClassLoader loader = new MIDletClassLoader(getClass().getClassLoader());
		Assert.assertTrue(loader.classLoadByParent("javax.microedition.lcdui.Display"));
		Assert.assertTrue(loader.classLoadByParent("com.nokia.mid.ui.DirectGraphics"));
		Assert.assertTrue(loader.classLoadByParent("com.mascotcapsule.micro3d.v3.Light"));
		Assert.assertTrue(loader.classLoadByParent("com.siemens.mp.game.Sound"));
		Assert.assertFalse(loader.classLoadByParent("com.fishlabs.game.Main"));
		Assert.assertFalse(loader.classLoadByParent("GOFMIDlet"));
	}

	@Test(expected = ClassNotFoundException.class)
	public void testMissingNonSystemClassThrowsClassNotFoundException() throws Exception {
		MIDletClassLoader loader = new MIDletClassLoader(getClass().getClassLoader());
		loader.loadClass("com.example.DoesNotExistAtAll", false);
	}

	@Test
	public void testInstrumentationPreservesPrintStackTraceOverloadAndGetPropertyDefault() throws Exception {
		ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
		cw.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, "TestSample", null, "java/lang/Object", null);

		MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "run", "()Ljava/lang/String;", null, null);
		mv.visitCode();
		mv.visitTypeInsn(Opcodes.NEW, "java/lang/Exception");
		mv.visitInsn(Opcodes.DUP);
		mv.visitLdcInsn("ok");
		mv.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Exception", "<init>", "(Ljava/lang/String;)V");
		mv.visitTypeInsn(Opcodes.NEW, "java/io/PrintStream");
		mv.visitInsn(Opcodes.DUP);
		mv.visitTypeInsn(Opcodes.NEW, "java/io/ByteArrayOutputStream");
		mv.visitInsn(Opcodes.DUP);
		mv.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/io/ByteArrayOutputStream", "<init>", "()V");
		mv.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/io/PrintStream", "<init>", "(Ljava/io/OutputStream;)V");
		mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/Throwable", "printStackTrace", "(Ljava/io/PrintStream;)V");
		mv.visitLdcInsn("neutron.nonexistent.test.prop");
		mv.visitLdcInsn("fallback");
		mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperty", "(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;");
		mv.visitInsn(Opcodes.ARETURN);
		mv.visitMaxs(0, 0);
		mv.visitEnd();
		cw.visitEnd();

		byte[] instrumented = ClassPreprocessor.instrument(new ByteArrayInputStream(cw.toByteArray()), new InstrumentationConfig());
		Assert.assertNotNull(instrumented);

		Class<?> defined = new ClassLoader(getClass().getClassLoader()) {
			Class<?> define(byte[] b) {
				return defineClass("TestSample", b, 0, b.length);
			}
		}.define(instrumented);

		Object result = defined.getMethod("run").invoke(null);
		Assert.assertEquals("fallback", result);
	}
}
