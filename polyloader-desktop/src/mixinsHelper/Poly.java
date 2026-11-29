package org.im.polyloader.mixinsHelper;

import arc.graphics.Color;
import arc.graphics.Texture;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.TextureRegion;
import arc.math.Mathf;
import arc.util.Time;
import arc.util.Tmp;
import mindustry.graphics.Pal;

public class Poly {
    public float x, y;
    public float vx, vy;
    public float width, height;
    public float rotation;
    public float friction = 0.9f;
    public float time = 0f;
    private final Texture texture;
    public Poly(Texture texture, float x, float y, float width, float height, float rotation) {
        this.width = width;
        this.height = height;
        this.texture = texture;
        this.x = x;
        this.y = y;
        this.rotation = rotation;
    }
    public void draw() {
        if (texture == null || texture.isDisposed())
            return;
        Tmp.c3.set(Draw.getColor());
        // Draw Poly Shadow
        Draw.color(Tmp.c2.set(Color.black).a(0.8f));
        Draw.rect(new TextureRegion(texture), x - width, y - height, width, height, rotation);
        // Draw Flame
        Draw.color(Pal.accent);
        float rad = (rotation + 180) * Mathf.degreesToRadians;
        float size = Mathf.sin(4 * time);
        size *= size;
        size = (size + 1f) * height / 8f;
        float dir_x = Mathf.sin(rad);
        float dir_y = -Mathf.cos(rad);
        Fill.circle(-dir_x * height * 0.5f + x, -dir_y * height * 0.5f + y, size);
        // Draw Poly
        Draw.reset();
        Draw.rect(new TextureRegion(texture), x, y, width, height, rotation);
        Draw.color(Tmp.c3);
    }
    long previousTime = Time.millis();
    public void update() {
        float deltaTime = Time.timeSinceMillis(previousTime) / 1000f;
        previousTime = Time.millis();

        time += deltaTime;
        if (vx*vx + vy*vy > 100) {
            float newAngle = Mathf.angle(vy, -vx);
            rotation = Mathf.slerp(rotation, newAngle, 0.5f);
        }
        x += vx * deltaTime;
        y += vy * deltaTime;
        vx *= friction;
        vy *= friction;

        float s = Mathf.sin(time);
        float c = Mathf.cos(time);
        vx += s * width * 0.1f;
        vy += c * height * 0.1f;
    }
    public void dispose() {
        texture.dispose();
    }
}
