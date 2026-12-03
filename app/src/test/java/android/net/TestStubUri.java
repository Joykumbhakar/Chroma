package android.net;

import android.os.Parcel;
import java.util.Collections;
import java.util.List;

/**
 * Concrete package-local Uri stub for JVM unit tests where android.jar method bodies are stubs.
 */
public final class TestStubUri extends Uri {
    private TestStubUri() {}

    public static Uri create() {
        try {
            Class<?> unsafeClass = Class.forName("sun.misc.Unsafe");
            java.lang.reflect.Field field = unsafeClass.getDeclaredField("theUnsafe");
            field.setAccessible(true);
            Object unsafe = field.get(null);
            java.lang.reflect.Method alloc = unsafeClass.getMethod("allocateInstance", Class.class);
            return (Uri) alloc.invoke(unsafe, TestStubUri.class);
        } catch (Exception e) {
            throw new RuntimeException("Failed to allocate TestStubUri for JVM unit test", e);
        }
    }

    @Override public boolean isHierarchical() { return true; }
    @Override public boolean isOpaque() { return false; }
    @Override public boolean isRelative() { return false; }
    @Override public boolean isAbsolute() { return true; }
    @Override public String getScheme() { return "file"; }
    @Override public String getSchemeSpecificPart() { return "///stub.mp4"; }
    @Override public String getEncodedSchemeSpecificPart() { return "///stub.mp4"; }
    @Override public String getAuthority() { return null; }
    @Override public String getEncodedAuthority() { return null; }
    @Override public String getUserInfo() { return null; }
    @Override public String getEncodedUserInfo() { return null; }
    @Override public String getHost() { return null; }
    @Override public int getPort() { return -1; }
    @Override public String getPath() { return "/stub.mp4"; }
    @Override public String getEncodedPath() { return "/stub.mp4"; }
    @Override public String getQuery() { return null; }
    @Override public String getEncodedQuery() { return null; }
    @Override public String getFragment() { return null; }
    @Override public String getEncodedFragment() { return null; }
    @Override public List<String> getPathSegments() { return Collections.singletonList("stub.mp4"); }
    @Override public String getLastPathSegment() { return "stub.mp4"; }
    @Override public String toString() { return "file:///stub.mp4"; }
    @Override public Uri.Builder buildUpon() { throw new UnsupportedOperationException(); }
    @Override public int describeContents() { return 0; }
    @Override public void writeToParcel(Parcel dest, int flags) {}
}
