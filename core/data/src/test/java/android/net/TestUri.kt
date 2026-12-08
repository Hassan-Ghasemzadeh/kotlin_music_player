package android.net

import android.os.Parcel

class TestUri(private val uriString: String = "content://test/backup.m3u") : Uri() {
    override fun isHierarchical(): Boolean = false
    override fun isOpaque(): Boolean = false
    override fun isAbsolute(): Boolean = false
    override fun getScheme(): String = "content"
    override fun getSchemeSpecificPart(): String = ""
    override fun getEncodedSchemeSpecificPart(): String = ""
    override fun getAuthority(): String = ""
    override fun getEncodedAuthority(): String = ""
    override fun getFragment(): String = ""
    override fun getEncodedFragment(): String = ""
    override fun getPath(): String = ""
    override fun getEncodedPath(): String = ""
    override fun getQuery(): String = ""
    override fun getEncodedQuery(): String = ""
    override fun getPathSegments(): List<String> = emptyList()
    override fun getLastPathSegment(): String = uriString.substringAfterLast('/')
    override fun getHost(): String = ""
    override fun getPort(): Int = -1
    override fun getUserInfo(): String = ""
    override fun getEncodedUserInfo(): String = ""
    override fun isRelative(): Boolean = false
    override fun buildUpon(): Builder? = null
    override fun writeToParcel(dest: Parcel, flags: Int) {}
    override fun describeContents(): Int = 0
    override fun toString(): String = uriString
    override fun equals(other: Any?): Boolean = other is Uri && other.toString() == uriString
    override fun hashCode(): Int = uriString.hashCode()
}
