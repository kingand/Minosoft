/*
 * Minosoft
 * Copyright (C) 2026 kingand (added in a fork of Minosoft, Copyright (C) 2020-2026 Moritz Zwerger)
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * This software is not affiliated with Mojang AB, the original developer of Minecraft.
 */

#version 330 core

out lowp vec4 foutColor;

in vec2 finPosition;

uniform float uAlpha;

#define CENTER vec2(0.0f, -0.15f)
#define INNER 0.62f
#define OUTER 0.80f
#define SOFT_EDGE 0.12f
#define STRENGTH 0.75f

// red outside, violet inside
vec3 rainbow(float position) {
    float hue = position * 0.78f;
    vec3 color = clamp(abs(mod(hue * 6.0f + vec3(0.0f, 4.0f, 2.0f), 6.0f) - 3.0f) - 1.0f, 0.0f, 1.0f);
    return mix(color, vec3(1.0f), 0.15f);
}

void main() {
    float position = (OUTER - distance(finPosition, CENTER)) / (OUTER - INNER);
    if (position <= 0.0f || position >= 1.0f) discard;

    float edge = smoothstep(0.0f, SOFT_EDGE, position) * smoothstep(0.0f, SOFT_EDGE, 1.0f - position);
    float horizon = smoothstep(-0.08f, 0.12f, finPosition.y);
    foutColor = vec4(rainbow(position), uAlpha * edge * horizon * STRENGTH);
}
