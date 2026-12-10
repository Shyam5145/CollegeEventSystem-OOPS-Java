package utilities;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

import exceptions.DataFileException;

/** Reads and writes text files using byte streams. */
public class FileStore {
    private final File folder;

    public FileStore(String folderPath) throws DataFileException {
        this.folder = new File(folderPath);
        if (!folder.isDirectory() && !folder.mkdirs()) {
            throw new DataFileException("Cannot create data folder " + folderPath, null);
        }
    }

    public boolean exists(String fileName) {
        return new File(folder, fileName).exists();
    }

    public List<String> readLines(String fileName) throws DataFileException {
        List<String> lines = new ArrayList<>();
        InputStream in = null;
        try {
            in = new BufferedInputStream(new FileInputStream(new File(folder, fileName)));
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buffer = new byte[1024];
            int count;
            while ((count = in.read(buffer)) != -1) {
                bytes.write(buffer, 0, count);
            }
            // String constructor: build text from bytes
            String content = new String(bytes.toByteArray(), StandardCharsets.UTF_8);
            for (String line : content.split("\n")) {
                if (!line.trim().isEmpty()) {
                    lines.add(line);
                }
            }
        } catch (FileNotFoundException e) {
            return lines;               // no file yet means no records yet
        } catch (IOException e) {
            throw new DataFileException("Could not read " + fileName, e);
        } finally {
            if (in != null) {
                try {                   // nested try inside finally
                    in.close();
                } catch (IOException e) {
                    System.err.println("Warning: could not close " + fileName);
                }
            }
        }
        return lines;
    }

    /** Writes to a temporary file first, so a crash cannot leave half a file. */
    public void writeLines(String fileName, List<String> lines) throws DataFileException {
        File target = new File(folder, fileName);
        File temp = new File(folder, fileName + ".tmp");
        try {
            try (OutputStream out = new BufferedOutputStream(new FileOutputStream(temp))) {
                for (String line : lines) {
                    out.write((line + "\n").getBytes(StandardCharsets.UTF_8));
                }
            }
            Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new DataFileException("Could not save " + fileName, e);
        }
    }
}
