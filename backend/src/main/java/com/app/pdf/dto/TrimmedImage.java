package com.app.pdf.dto;

import java.awt.image.BufferedImage;

public record TrimmedImage(BufferedImage image, int width, int height) {}
