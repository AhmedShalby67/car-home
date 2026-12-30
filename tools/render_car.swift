// Pictures of the car from behind, from a 3D model. Usage: render_car MODEL.usdz OUT_DIR WIDTH HEIGHT YAW...
// For each yaw: base_N.png with black paint, and lit_N.png with white paint. What is between the two is the light on the paint,
// so the app can mix any colour. Prints where the plate and the lamps are (parts of the width and height).
import AppKit
import SceneKit
import SceneKit.ModelIO

let args = CommandLine.arguments
let out = args[2], width = Int(args[3])!, height = Int(args[4])!, yaws = args[5...].map { Double($0)! }

let scene = try SCNScene(url: URL(fileURLWithPath: args[1]))
let model = SCNNode()
for child in scene.rootNode.childNodes { model.addChildNode(child) }
scene.rootNode.addChildNode(model)

var parts: [String: [SCNMaterial]] = [:]
model.enumerateHierarchy { node, _ in node.geometry?.materials.forEach { parts[$0.name ?? "", default: []].append($0) } }
func dress(_ name: String, _ colour: NSColor, metal: CGFloat, rough: CGFloat, alpha: CGFloat = 1, coat: CGFloat = 0, glow: NSColor? = nil) {
    for m in parts[name] ?? [] {
        m.lightingModel = .physicallyBased
        m.diffuse.contents = colour
        m.metalness.contents = metal
        m.roughness.contents = rough
        m.transparency = alpha
        m.transparencyMode = .dualLayer
        m.clearCoat.contents = coat
        m.clearCoatRoughness.contents = 0.05
        m.emission.contents = glow ?? NSColor.black
        m.isDoubleSided = true
    }
}
func grey(_ v: CGFloat) -> NSColor { NSColor(srgbRed: v, green: v, blue: v, alpha: 1) }
dress("Carro_Cromado", grey(0.85), metal: 1, rough: 0.12)
dress("Carro_Plastico", grey(0.045), metal: 0, rough: 0.55)
dress("Carro_Interno", grey(0.05), metal: 0, rough: 0.8)
dress("Carro_Vidros_1", grey(0.02), metal: 0, rough: 0.03, alpha: 0.82)
dress("Carro_Vidros", grey(0.02), metal: 0, rough: 0.03, alpha: 0.35)
dress("Carro_Vidro_R", NSColor(srgbRed: 0.75, green: 0.01, blue: 0.02, alpha: 1), metal: 0, rough: 0.06, alpha: 0.9, coat: 1, glow: NSColor(srgbRed: 0.35, green: 0, blue: 0.01, alpha: 1))
dress("Carro_Vidro_Laranja", NSColor(srgbRed: 0.8, green: 0.35, blue: 0.05, alpha: 1), metal: 0, rough: 0.1)
dress("Carro_Roda", grey(0.6), metal: 0.9, rough: 0.3)

/// The lenses of the tail lamps are red; the model has them clear, with the windows.
let lens = SCNMaterial()
lens.name = "lens"
parts["lens"] = [lens]
dress("lens", NSColor(srgbRed: 0.55, green: 0.0, blue: 0.015, alpha: 1), metal: 0, rough: 0.05, alpha: 0.6, coat: 1, glow: NSColor(srgbRed: 0.26, green: 0.0, blue: 0.01, alpha: 1))
model.enumerateHierarchy { node, _ in
    guard let shape = node.geometry, shape.firstMaterial?.name == "Carro_Vidros" else { return }
    let (low, high) = node.boundingBox
    let a = node.convertPosition(low, to: model), b = node.convertPosition(high, to: model)
    if (a.z + b.z) / 2 < -130 && (a.y + b.y) / 2 < 108 { shape.materials = [lens] }
}

/// A soft studio: bright above, a glow at the horizon, dark road below.
let studio = NSImage(size: NSSize(width: 1024, height: 512), flipped: false) { box in
    NSGradient(colorsAndLocations: (grey(0.05), 0), (grey(0.10), 0.47), (grey(0.75), 0.52), (grey(0.35), 0.66), (grey(0.62), 0.82), (grey(0.95), 1))!.draw(in: box, angle: 90)
    return true
}
scene.lightingEnvironment.contents = studio
scene.lightingEnvironment.intensity = 1.5
let sun = SCNNode()
sun.light = SCNLight()
sun.light!.type = .directional
sun.light!.intensity = 650
sun.look(at: SCNVector3(0.35, -0.9, 0.9))
scene.rootNode.addChildNode(sun)

let eye = SCNNode()
eye.camera = SCNCamera()
eye.camera!.fieldOfView = 15.5
eye.camera!.zNear = 10
eye.camera!.zFar = 3000
eye.camera!.wantsHDR = false
eye.position = SCNVector3(0, 235, -760)
eye.look(at: SCNVector3(0, 67, -60))
scene.rootNode.addChildNode(eye)
scene.background.contents = NSColor.clear

let renderer = SCNRenderer(device: MTLCreateSystemDefaultDevice(), options: nil)
renderer.scene = scene
renderer.pointOfView = eye
let size = CGSize(width: width, height: height)
/// The holder of a 520 x 110 mm plate (its middle and slope come from the model), then the two lamps.
let plate = [(26.0, 58.0, -178.0), (-26.0, 58.0, -178.0), (-26.0, 47.0, -179.0), (26.0, 47.0, -179.0)], lamps = [(63.0, 92.0, -160.0), (-63.0, 92.0, -160.0)]

for (name, paint) in [("base", grey(0)), ("lit", grey(1))] {
    dress("Carro_Pintura", paint, metal: 0, rough: 0.3, coat: 1)
    for (index, yaw) in yaws.enumerated() {
        model.eulerAngles = SCNVector3(0, yaw * .pi / 180, 0)
        let picture = renderer.snapshot(atTime: 0, with: size, antialiasingMode: .multisampling4X)
        let png = NSBitmapImageRep(data: picture.tiffRepresentation!)!.representation(using: .png, properties: [:])!
        try png.write(to: URL(fileURLWithPath: "\(out)/\(name)_\(index).png"))
        if name == "lit" { continue }
        let spots = (plate + lamps).map { spot -> String in
            let at = renderer.projectPoint(model.convertPosition(SCNVector3(spot.0, spot.1, spot.2), to: nil))
            return String(format: "%.4f %.4f", Double(at.x) / Double(width), 1 - Double(at.y) / Double(height))
        }
        print(spots.joined(separator: " "))
    }
}
