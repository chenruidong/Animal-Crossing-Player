#!/usr/bin/env python3
"""
Generate Android launcher icons with "ACM" text for all density buckets.
Creates both square (ic_launcher.png) and round (ic_launcher_round.png) versions.

Requires Pillow: pip3 install Pillow
"""

try:
    from PIL import Image, ImageDraw, ImageFont
except ImportError:
    print("Error: Pillow is not installed.")
    print("Please install it with: pip3 install Pillow")
    print("Or: python3 -m pip install --user Pillow")
    exit(1)

import os

# Icon sizes for different densities
SIZES = {
    'mdpi': 48,
    'hdpi': 72,
    'xhdpi': 96,
    'xxhdpi': 144,
    'xxxhdpi': 192
}

# Colors
BACKGROUND_COLOR = (76, 175, 80)  # Green color (Animal Crossing theme)
TEXT_COLOR = (255, 255, 255)  # White text

def create_square_icon(size):
    """Create a square icon with ACM text."""
    # Create image with transparent background
    img = Image.new('RGB', (size, size), BACKGROUND_COLOR)
    draw = ImageDraw.Draw(img)
    
    # Try to use a nice font, fallback to default if not available
    try:
        # Try to use a bold font
        font_size = int(size * 0.4)
        font = ImageFont.truetype("/System/Library/Fonts/Helvetica.ttc", font_size)
    except:
        try:
            font = ImageFont.truetype("/System/Library/Fonts/Arial.ttf", int(size * 0.4))
        except:
            # Fallback to default font
            font = ImageFont.load_default()
    
    # Draw text centered
    text = "ACM"
    # Get text bounding box
    bbox = draw.textbbox((0, 0), text, font=font)
    text_width = bbox[2] - bbox[0]
    text_height = bbox[3] - bbox[1]
    
    # Calculate position to center text
    x = (size - text_width) / 2
    y = (size - text_height) / 2 - bbox[1]
    
    # Draw text
    draw.text((x, y), text, fill=TEXT_COLOR, font=font)
    
    return img

def create_round_icon(size):
    """Create a round icon with ACM text."""
    # Create image with transparent background
    img = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)
    
    # Draw circle background
    padding = int(size * 0.1)  # 10% padding
    draw.ellipse([padding, padding, size - padding, size - padding], 
                 fill=BACKGROUND_COLOR)
    
    # Try to use a nice font
    try:
        font_size = int(size * 0.35)
        font = ImageFont.truetype("/System/Library/Fonts/Helvetica.ttc", font_size)
    except:
        try:
            font = ImageFont.truetype("/System/Library/Fonts/Arial.ttf", int(size * 0.35))
        except:
            font = ImageFont.load_default()
    
    # Draw text centered
    text = "ACM"
    bbox = draw.textbbox((0, 0), text, font=font)
    text_width = bbox[2] - bbox[0]
    text_height = bbox[3] - bbox[1]
    
    x = (size - text_width) / 2
    y = (size - text_height) / 2 - bbox[1]
    
    draw.text((x, y), text, fill=TEXT_COLOR, font=font)
    
    return img

def main():
    base_dir = "app/src/main/res"
    
    # Create directories and generate icons
    for density, size in SIZES.items():
        mipmap_dir = os.path.join(base_dir, f"mipmap-{density}")
        os.makedirs(mipmap_dir, exist_ok=True)
        
        print(f"Generating icons for {density} ({size}x{size})...")
        
        # Generate square icon
        square_icon = create_square_icon(size)
        square_path = os.path.join(mipmap_dir, "ic_launcher.png")
        square_icon.save(square_path, "PNG")
        print(f"  Created: {square_path}")
        
        # Generate round icon
        round_icon = create_round_icon(size)
        round_path = os.path.join(mipmap_dir, "ic_launcher_round.png")
        round_icon.save(round_path, "PNG")
        print(f"  Created: {round_path}")
    
    print("\nAll icons generated successfully!")

if __name__ == "__main__":
    main()

