"""Score the native portrait test output against the supplied catalogue.

Run from the repository root with Python 3, PyMuPDF, Pillow, NumPy and SciPy >=1.10.
Usage: python tools/portrait_ssim.py reference.pdf [app/build/portraits]
"""

import argparse
from io import BytesIO
from pathlib import Path

import fitz
import numpy as np
from PIL import Image
from scipy.ndimage import gaussian_filter


# Live maps and system windows are not represented by the host graphics layer.
EXCLUDED = {2, 8, 9, 11, 12, 13, 14}


def luminance(image):
    resized = image.convert("RGB").resize((390, 844), Image.Resampling.LANCZOS)
    return np.asarray(resized.convert("L"), dtype=float)


def ssim(reference, render):
    def blur(values):
        return gaussian_filter(values, sigma=1.5, radius=5)

    x, y = luminance(reference), luminance(render)
    u, v = blur(x), blur(y)
    c1, c2 = (0.01 * 255) ** 2, (0.03 * 255) ** 2
    brightness = (2 * u * v + c1) / (u * u + v * v + c1)
    covariance = blur(x * y) - u * v
    variance_sum = blur(x * x) - u * u + blur(y * y) - v * v
    structure = (2 * covariance + c2) / (variance_sum + c2)
    return (brightness * structure)[5:-5, 5:-5].mean()


def reference_ids(pdf):
    if len(pdf) != 16:
        raise ValueError("Expected the 16-page ContextRoute catalogue")
    for page_number in range(1, 16):
        page = pdf[page_number]
        images = [item[0] for item in page.get_images() if 380 <= item[2] <= 400]
        if len(images) != 2:
            raise ValueError(f"Expected two portraits on page {page_number + 1}")
        # Page 9 lists its images in reverse order in the PDF resource dictionary.
        yield from sorted(images, key=lambda ref: page.get_image_rects(ref)[0].x0)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("pdf", type=Path)
    parser.add_argument("portraits", nargs="?", type=Path, default=Path("app/build/portraits"))
    args = parser.parse_args()
    scores = []
    with fitz.open(args.pdf) as pdf:
        for number, ref in enumerate(reference_ids(pdf), start=1):
            with Image.open(args.portraits / f"{number}.png") as actual:
                if number in EXCLUDED:
                    print(f"{number:02} excluded")
                    continue
                with Image.open(BytesIO(pdf.extract_image(ref)["image"])) as expected:
                    value = ssim(expected, actual)
                scores.append(value)
                print(f"{number:02} {value:.4f}")
    print(f"Mean of {len(scores)} portraits {np.mean(scores):.4f}")


if __name__ == "__main__":
    main()
