package io.github.toprakesen.okey;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;

/** Lets the app the player chose read the one picture that is being shared; nothing else, and only while it has the permission. */
public final class ShareProvider extends ContentProvider {
    static final String NAME = "okey.png";

    static File file(android.content.Context c) { return new File(new File(c.getCacheDir(), "share"), NAME); }

    static Uri uri(android.content.Context c) { return Uri.parse("content://" + c.getPackageName() + ".share/" + NAME); }

    private File asked(Uri u) throws FileNotFoundException {
        File f = file(getContext());
        if (!NAME.equals(u.getLastPathSegment()) || u.getPathSegments().size() != 1 || !f.isFile()) throw new FileNotFoundException(u.toString());
        return f;
    }

    @Override public boolean onCreate() { return true; }

    @Override public String getType(Uri u) { return "image/png"; }

    @Override public ParcelFileDescriptor openFile(Uri u, String mode) throws FileNotFoundException {
        if (!"r".equals(mode)) throw new FileNotFoundException("read only");
        return ParcelFileDescriptor.open(asked(u), ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override public Cursor query(Uri u, String[] want, String where, String[] args, String order) {
        try {
            File f = asked(u);
            String[] cols = want != null ? want : new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
            Object[] row = new Object[cols.length];
            for (int i = 0; i < cols.length; i++) row[i] = OpenableColumns.DISPLAY_NAME.equals(cols[i]) ? NAME : OpenableColumns.SIZE.equals(cols[i]) ? (Object) f.length() : null;
            MatrixCursor c = new MatrixCursor(cols, 1);
            c.addRow(row);
            return c;
        } catch (FileNotFoundException e) {
            return null;
        }
    }

    @Override public Uri insert(Uri u, ContentValues v) { throw new UnsupportedOperationException(); }
    @Override public int delete(Uri u, String where, String[] args) { throw new UnsupportedOperationException(); }
    @Override public int update(Uri u, ContentValues v, String where, String[] args) { throw new UnsupportedOperationException(); }
}