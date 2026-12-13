fn main() {
    #[cfg(windows)]
    {
        let mut res = winresource::WindowsResource::new();
        res.set_icon("icons/icon.ico");

        let version = env!("CARGO_PKG_VERSION");
        res.set("CompanyName", "Reze");
        res.set("ProductName", "Reze");
        res.set("FileDescription", "Reze");
        res.set("LegalCopyright", "© 2026 Reze contributors. Free software under GPL-3.0; see ATTRIBUTION.md for all authors.");
        res.set("OriginalFilename", "reze_app.exe");
        res.set("InternalName", "reze_app");
        res.set("FileVersion", version);
        res.set("ProductVersion", version);

        res.compile()
            .expect("failed to embed Windows icon resource");
    }
}
