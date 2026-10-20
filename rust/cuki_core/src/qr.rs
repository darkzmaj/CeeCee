use qrcode::{EcLevel, QrCode};

/// Returns (width, row-major dark modules).
pub fn matrix(text: &str) -> Option<(usize, Vec<bool>)> {
    let code = QrCode::with_error_correction_level(text.as_bytes(), EcLevel::M).ok()?;
    let w = code.width();
    let colors = code.to_colors();
    Some((w, colors.into_iter().map(|c| c == qrcode::Color::Dark).collect()))
}
