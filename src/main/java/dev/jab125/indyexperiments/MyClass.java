package dev.jab125.indyexperiments;

import java.lang.invoke.MethodHandle;

public class MyClass {
	public int x;
	public int y;
	public int z;
	public String hi;
	public boolean bool = true;

	@Override
	public native String toString();

	public static native MethodHandle xMethodHandle();
}
