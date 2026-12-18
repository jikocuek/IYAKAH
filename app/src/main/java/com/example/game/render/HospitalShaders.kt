package com.example.game.render

import android.opengl.GLES20

object HospitalShaders {

    const val LIT_VERTEX = """
        precision highp float;
        attribute vec3 aPosition;
        attribute vec3 aNormal;
        attribute vec2 aTexCoord;
        attribute vec3 aColor;

        uniform mat4 uMVPMatrix;

        varying vec3 vWorldPos;
        varying vec3 vNormal;
        varying vec2 vTexCoord;
        varying vec3 vColor;

        void main() {
            vWorldPos = aPosition;
            vNormal = aNormal;
            vTexCoord = aTexCoord;
            vColor = aColor;
            gl_Position = uMVPMatrix * vec4(aPosition, 1.0);
        }
    """

    const val LIT_FRAGMENT = """
        #ifdef GL_FRAGMENT_PRECISION_HIGH
        precision highp float;
        #else
        precision mediump float;
        #endif

        const int MAX_LIGHTS = 8;

        uniform sampler2D uTexture;
        uniform vec3 uCamPos;
        uniform vec3 uAmbientColor;
        uniform vec3 uFogColor;
        uniform float uFogDensity;
        uniform float uBrightness;
        uniform float uShininess;
        uniform float uSpecStrength;
        uniform float uWetness;
        uniform float uEmissive;
        uniform float uAlphaCutoff;
        uniform float uAlphaMul;
        uniform float uGhostMode;
        uniform float uRimBoost;

        // Flashlight spotlight
        uniform vec3 uFlashPos;
        uniform vec3 uFlashDir;
        uniform vec3 uFlashColor;
        uniform float uFlashIntensity;
        uniform float uFlashInnerCos;
        uniform float uFlashOuterCos;

        // Dynamic hospital point lights (xyz=pos, w=radius; rgb=color, a=intensity)
        uniform int uLightCount;
        uniform vec4 uLightPosRad[MAX_LIGHTS];
        uniform vec4 uLightColorInt[MAX_LIGHTS];

        varying vec3 vWorldPos;
        varying vec3 vNormal;
        varying vec2 vTexCoord;
        varying vec3 vColor;

        void main() {
            vec4 tex = texture2D(uTexture, vTexCoord);
            float finalAlpha = tex.a * uAlphaMul;
            if (finalAlpha < uAlphaCutoff) discard;

            vec3 albedo = tex.rgb * vColor;
            vec3 toCam = uCamPos - vWorldPos;
            float dist = length(toCam);
            vec3 V = toCam / max(dist, 0.0001);

            vec3 lit;
            if (uEmissive > 0.5) {
                lit = albedo * uEmissive;
            } else {
                vec3 N = normalize(vNormal);
                float isGhost = step(0.5, uGhostMode);
                // Ambient base plus subtle hemisphere sky/floor bounce
                float hemi = 0.5 + 0.5 * N.y;
                lit = albedo * (uAmbientColor * (0.68 + 0.32 * hemi + isGhost * 0.48));

                // Wet puddle mask + subtle micro-contrast from world variation
                float puddle = uWetness * smoothstep(0.28, 0.65,
                    0.5 + 0.28 * sin(vWorldPos.x * 1.9 + vWorldPos.z * 1.3)
                        + 0.22 * cos(vWorldPos.x * 3.1 - vWorldPos.z * 2.4));
                float texLuma = dot(tex.rgb, vec3(0.299, 0.587, 0.114));
                float microGrain = mix(1.0, 0.88 + 0.24 * texLuma, 0.32 * (1.0 - isGhost));
                float specPow = mix(uShininess, 84.0, puddle);
                float ndotv = max(0.0, dot(N, V));
                float fresnel = pow(max(0.001, 1.0 - ndotv), 3.0);
                float specScale = (uSpecStrength + puddle * (0.78 + 0.58 * fresnel)) * microGrain;

                // Handheld flashlight spotlight with smooth cone & realistic hotspot lens ring
                if (uFlashIntensity > 0.005) {
                    vec3 toFrag = vWorldPos - uFlashPos;
                    float fDist = length(toFrag);
                    vec3 L = -toFrag / max(fDist, 0.0001);
                    float theta = dot(-L, uFlashDir);
                    float spot = clamp((theta - uFlashOuterCos) / max(uFlashInnerCos - uFlashOuterCos, 0.001), 0.0, 1.0);
                    spot = spot * spot * (3.0 - 2.0 * spot);
                    float hotspot = 1.0 + 0.32 * smoothstep(uFlashInnerCos, 0.996, theta);
                    float atten = 1.0 / (1.0 + 0.09 * fDist + 0.022 * fDist * fDist);
                    float ndotl = max(0.0, dot(N, L));
                    // Softer wrap on ghost billboard so she catches the flashlight beam naturally
                    float wrapBias = mix(0.14, 0.55, isGhost);
                    float wrap = max(0.0, (dot(N, L) + wrapBias) / (1.0 + wrapBias));
                    vec3 H = normalize(L + V);
                    float spec = pow(max(0.0001, dot(N, H)), specPow) * specScale * (0.35 + 0.65 * ndotl);
                    vec3 fLight = uFlashColor * (uFlashIntensity * spot * hotspot * atten);
                    lit += albedo * fLight * wrap + fLight * spec;
                }

                // Nearest dynamic hospital point lights (fluorescent / emergency red / tungsten)
                for (int i = 0; i < MAX_LIGHTS; i++) {
                    if (i >= uLightCount) break;
                    vec4 pr = uLightPosRad[i];
                    vec3 toL = pr.xyz - vWorldPos;
                    float lDist = length(toL);
                    float rad = pr.w;
                    if (lDist < rad) {
                        vec4 ci = uLightColorInt[i];
                        vec3 L = toL / max(lDist, 0.0001);
                        float normD = lDist / rad;
                        float window = max(0.0, 1.0 - normD * normD);
                        float atten = (window * window) / (1.0 + 0.17 * lDist + 0.038 * lDist * lDist);
                        float wrapBias = mix(0.18, 0.65, isGhost);
                        float ndotl = max(0.0, (dot(N, L) + wrapBias) / (1.0 + wrapBias));
                        vec3 H = normalize(L + V);
                        float spec = pow(max(0.0001, dot(N, H)), specPow) * specScale * 0.85;
                        vec3 pLight = ci.rgb * (ci.a * atten);
                        lit += albedo * pLight * ndotl + pLight * spec;
                    }
                }

                // Very subtle close-range silhouette boost so pitch-black corners stay readable
                float closeRim = (1.0 - smoothstep(0.0, 4.0, dist)) * 0.05;
                lit += albedo * vec3(closeRim * 0.85, closeRim, closeRim * 0.96);

                // Ghost eerie self-luminance on bright eyes/pale face & spectral rim outline
                if (isGhost > 0.5) {
                    float eyeLift = smoothstep(0.42, 0.85, texLuma) * 0.34;
                    lit += tex.rgb * (eyeLift * (0.65 + 0.35 * uRimBoost));
                    lit += vec3(0.55, 0.68, 0.68) * (fresnel * uRimBoost * (0.3 + 0.7 * texLuma));
                }
            }

            // Exponential squared atmospheric fog (ghost melts subtly softer into far mist)
            float fogAmt = 1.0 - exp(-(dist * uFogDensity) * (dist * uFogDensity));
            fogAmt = clamp(fogAmt, 0.0, 0.97);
            vec3 color = mix(lit, uFogColor, fogAmt * mix(1.0, 0.78, step(0.5, uGhostMode)));
            if (uGhostMode > 0.5) {
                finalAlpha *= (1.0 - smoothstep(11.0, 26.0, dist) * 0.55);
            }

            // Cinematic brightness & ACES-inspired filmic tone-mapping + subtle cool/warm horror grade
            color *= uBrightness * 1.12;
            color = (color * (2.51 * color + 0.03)) / (color * (2.43 * color + 0.59) + 0.14);
            float luma = dot(color, vec3(0.299, 0.587, 0.114));
            vec3 shadowTint = vec3(0.89, 1.01, 1.03);
            vec3 hiTint = vec3(1.05, 1.00, 0.94);
            color *= mix(shadowTint, hiTint, smoothstep(0.12, 0.66, luma));
            color = clamp(pow(max(color, vec3(0.0)), vec3(0.91)), 0.0, 1.0);

            gl_FragColor = vec4(color, finalAlpha);
        }
    """

    const val PARTICLE_VERTEX = """
        precision highp float;
        attribute vec3 aPosition;
        attribute float aPhase;

        uniform mat4 uMVPMatrix;
        uniform vec3 uCamPos;
        uniform float uTime;
        uniform float uViewportHeight;

        varying float vAlpha;
        varying vec3 vWorldPos;

        void main() {
            vec3 p = aPosition;
            p.x += sin(uTime * 0.55 + aPhase * 6.28) * 0.35;
            p.y += sin(uTime * 0.35 + aPhase * 9.13) * 0.22;
            p.z += cos(uTime * 0.48 + aPhase * 4.71) * 0.35;
            vWorldPos = p;
            float dist = max(0.8, length(p - uCamPos));
            vAlpha = (1.0 - smoothstep(1.5, 13.5, dist)) * smoothstep(0.5, 1.6, dist);
            gl_Position = uMVPMatrix * vec4(p, 1.0);
            gl_PointSize = clamp((uViewportHeight * 0.012) / dist, 1.5, 10.0);
        }
    """

    const val PARTICLE_FRAGMENT = """
        precision mediump float;
        uniform vec3 uFlashPos;
        uniform vec3 uFlashDir;
        uniform float uFlashIntensity;
        uniform float uFlashOuterCos;
        uniform float uBrightness;

        varying float vAlpha;
        varying vec3 vWorldPos;

        void main() {
            vec2 c = gl_PointCoord - vec2(0.5);
            float r = dot(c, c);
            if (r > 0.25) discard;
            float soft = (0.25 - r) * 4.0;

            float boost = 0.22;
            if (uFlashIntensity > 0.01) {
                vec3 d = normalize(vWorldPos - uFlashPos);
                float cone = smoothstep(uFlashOuterCos, uFlashOuterCos + 0.14, dot(d, uFlashDir));
                boost += cone * uFlashIntensity * 0.68;
            }
            vec3 col = vec3(0.76, 0.85, 0.80) * boost * uBrightness;
            gl_FragColor = vec4(col, vAlpha * soft * 0.42);
        }
    """

    fun compileProgram(vertSrc: String, fragSrc: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertSrc)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragSrc)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        val status = IntArray(1)
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) {
            val log = GLES20.glGetProgramInfoLog(prog)
            GLES20.glDeleteProgram(prog)
            throw RuntimeException("GLSL link failed: $log")
        }
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            val log = GLES20.glGetShaderInfoLog(shader)
            GLES20.glDeleteShader(shader)
            throw RuntimeException("GLSL compile failed: $log")
        }
        return shader
    }
}
