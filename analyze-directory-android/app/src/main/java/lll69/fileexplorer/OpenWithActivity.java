package lll69.fileexplorer;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.MimeTypeMap;

import androidx.annotation.Nullable;
import lll69.analyze.R;

import static android.content.Intent.ACTION_VIEW;

public class OpenWithActivity extends Activity {
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getIntent().getData() != null) {
            Intent intent = new Intent(ACTION_VIEW).setDataAndType(
                    getIntent().getData(),
                    "*/*");

            intent = Intent.createChooser(intent,
                    getString(R.string.open_file));
            startActivity(intent);
        }
        finish();
    }

    @Override
    protected void onResume() {
        super.onResume();
        finish();
    }

    @Override
    protected void onPause() {
        super.onPause();
        finish();
    }
}
