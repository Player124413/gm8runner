package dev.gm8runner;

import android.os.Bundle;
import android.view.WindowManager;
import java.util.ArrayList;
import org.libsdl.app.SDLActivity;

/** SDL owns the surface, lifecycle and the native main thread. */
public final class GameActivity extends SDLActivity {
    @Override protected String[] getLibraries() { return new String[]{"SDL3", "gm8runner"}; }

    @Override protected String[] getArguments() {
        ArrayList<String> args = new ArrayList<>();
        args.add("--touch-overlay");
        add(args, "--save-dir", getIntent().getStringExtra("save"));
        add(args, "--touch-layout", getIntent().getStringExtra("layout"));
        add(args, null, getIntent().getStringExtra("game"));
        return args.toArray(new String[0]);
    }

    private static void add(ArrayList<String> args, String flag, String value) {
        if (value == null || value.isEmpty()) return;
        if (flag != null) args.add(flag);
        args.add(value);
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }
}
