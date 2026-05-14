package dev.jab125.indyexperiments;

import java.lang.invoke.MethodHandle;

public class Main {
	static void main() throws Throwable {
		hi();
		MyClass myClass = new MyClass();
		myClass.x = 15;
		System.out.println(myClass);
		MyClass myClass1 = new MyClass();
		myClass1.x = 1577;
		System.out.println(myClass1);

		MethodHandle methodHandle = MyClass.xMethodHandle();
		int x = (int) methodHandle.invokeExact(myClass);
		System.out.println(x);
	}

	public static native void hi();
}
