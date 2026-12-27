package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.hardware.rev.RevHubOrientationOnRobot;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.IMU;
import com.qualcomm.robotcore.hardware.PwmControl;
import com.qualcomm.robotcore.hardware.ServoImplEx;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;

/*
 * CONTROLS (Logitech F310 with the switch on the back set to "X", not "D")
 *   Left stick          drive (FIELD ORIENTED: up is always away from you)
 *   Right stick (X)     turn
 *   Back                reset which way is "forward" (press with the robot facing away from you)
 *   A                   flywheel on/off (toggle)
 *   Right trigger (RT)  intake in (hold)
 *   Left trigger (LT)   intake out (hold, for jams)
 *   X                   switch the hood between position 1 and position 2
 *   D-pad left / right  turn the turret slowly (hold)
 *   B                   blocker: block / unblock (toggle)
 */
@TeleOp(name = "Teleop Drive + Shooter", group = "Main")
public class ShooterIntakeTeleop extends LinearOpMode {

    // ---------- Names in the Robot Controller configuration ----------
    // Drive motors (Expansion Hub).
    // Your config names (FL, FR, BL, BR) are as you see the robot when LOOKING AT ITS FRONT,
    // so they are mirrored from the robot's own left/right. The code below uses the robot's
    // own left/right (as if you were sitting on it facing forward), so the names are crossed:
    //   robot front left  = "FR" (Expansion port 1)
    //   robot front right = "FL" (Expansion port 0)
    //   robot back left   = "BR" (Expansion port 3)
    //   robot back right  = "BL" (Expansion port 2)
    // If the robot strafes or turns the wrong way, tell me and we'll adjust.
    private static final String FRONT_LEFT_NAME = "FR";
    private static final String FRONT_RIGHT_NAME = "FL";
    private static final String BACK_LEFT_NAME = "BR";
    private static final String BACK_RIGHT_NAME = "BL";

    private static final String SHOOTER_NAME = "shooter"; // Control Hub motor port 0
    private static final String INTAKE_NAME = "intake";   // Control Hub motor port 1
    private static final String HOOD_NAME = "hood";       // Control Hub servo port 0
    private static final String TURRET_1_NAME = "turret1"; // Control Hub servo port 3
    private static final String TURRET_2_NAME = "turret2"; // Control Hub servo port 4
    private static final String BLOCKER_NAME = "blocker";  // Control Hub servo port 5

    // ---------- Tuning ----------
    private static final double SHOOTER_POWER = 0.8;
    private static final double INTAKE_POWER = 0.9;
    private static final double TRIGGER_THRESHOLD = 0.1;  // how far a trigger must be pressed

    // Field-oriented driving needs to know how the Control Hub is mounted on the robot.
    // Look at the Control Hub: which way does the REV logo face, and which way do the
    // USB ports point? Change these two to match (UP, DOWN, FORWARD, BACKWARD, LEFT, RIGHT
    // are from the robot's point of view, sitting on it and facing forward).
    private static final RevHubOrientationOnRobot.LogoFacingDirection HUB_LOGO_DIRECTION =
            RevHubOrientationOnRobot.LogoFacingDirection.LEFT;
    private static final RevHubOrientationOnRobot.UsbFacingDirection HUB_USB_DIRECTION =
            RevHubOrientationOnRobot.UsbFacingDirection.UP;

    // Turret servos (continuous rotation). Keep this small so the turret moves very slowly.
    private static final double TURRET_POWER = 0.1;
    // If the two turret servos fight each other, flip ONE of these to true
    private static final boolean TURRET_1_REVERSED = false;
    private static final boolean TURRET_2_REVERSED = false;

    // Blocker servo. "Unblocked" is the resting spot, "blocked" is 60 degrees to the left
    // (a lower position number). Set BLOCKER_OPEN_POS to where your blocker rests when open.
    private static final double BLOCKER_OPEN_POS = 0.5;
    private static final double BLOCKER_MOVE_DEG = 60.0;

    // Hood servo (same numbers as the autonomous)
    private static final double SERVO_RANGE_DEG = 300.0;
    private static final double HOOD_POS_1 = 0.257;       // first position
    private static final double HOOD_MOVE_DEG = 90.0;     // second position is this far "up"

    @Override
    public void runOpMode() {
        DcMotor frontLeft = hardwareMap.get(DcMotor.class, FRONT_LEFT_NAME);
        DcMotor frontRight = hardwareMap.get(DcMotor.class, FRONT_RIGHT_NAME);
        DcMotor backLeft = hardwareMap.get(DcMotor.class, BACK_LEFT_NAME);
        DcMotor backRight = hardwareMap.get(DcMotor.class, BACK_RIGHT_NAME);

        DcMotor shooter = hardwareMap.get(DcMotor.class, SHOOTER_NAME);
        DcMotor intake = hardwareMap.get(DcMotor.class, INTAKE_NAME);

        ServoImplEx hood = hardwareMap.get(ServoImplEx.class, HOOD_NAME);
        hood.setPwmRange(new PwmControl.PwmRange(500, 2500));

        CRServo turret1 = hardwareMap.get(CRServo.class, TURRET_1_NAME);
        CRServo turret2 = hardwareMap.get(CRServo.class, TURRET_2_NAME);
        turret1.setDirection(TURRET_1_REVERSED ? DcMotorSimple.Direction.REVERSE : DcMotorSimple.Direction.FORWARD);
        turret2.setDirection(TURRET_2_REVERSED ? DcMotorSimple.Direction.REVERSE : DcMotorSimple.Direction.FORWARD);

        ServoImplEx blocker = hardwareMap.get(ServoImplEx.class, BLOCKER_NAME);
        blocker.setPwmRange(new PwmControl.PwmRange(500, 2500));

        // Gyro inside the Control Hub, used for field-oriented driving.
        // This needs a device named "imu" in the configuration (Scan adds it automatically).
        IMU imu = hardwareMap.get(IMU.class, "imu");
        imu.initialize(new IMU.Parameters(
                new RevHubOrientationOnRobot(HUB_LOGO_DIRECTION, HUB_USB_DIRECTION)));

        // Typical mecanum setup: left side reversed. If a wheel spins the wrong way,
        // flip that one wheel's direction here.
        frontLeft.setDirection(DcMotorSimple.Direction.REVERSE);
        backLeft.setDirection(DcMotorSimple.Direction.REVERSE);
        frontRight.setDirection(DcMotorSimple.Direction.FORWARD);
        backRight.setDirection(DcMotorSimple.Direction.FORWARD);

        // Flip to REVERSE if the intake or flywheel spins the wrong way
        shooter.setDirection(DcMotorSimple.Direction.FORWARD);
        intake.setDirection(DcMotorSimple.Direction.REVERSE);

        frontLeft.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        frontRight.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        backLeft.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        backRight.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        shooter.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
        intake.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);

        shooter.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        intake.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);

        // Hood positions (0 to 1). Position 2 is HOOD_MOVE_DEG "up" (lower number).
        double hoodPos1 = HOOD_POS_1;
        double hoodPos2 = hoodPos1 - (HOOD_MOVE_DEG / SERVO_RANGE_DEG);
        hoodPos1 = Math.max(0.0, Math.min(1.0, hoodPos1));
        hoodPos2 = Math.max(0.0, Math.min(1.0, hoodPos2));

        // Blocker positions (0 to 1). Blocked = 60 degrees to the left of open.
        double blockerOpen = BLOCKER_OPEN_POS;
        double blockerBlocked = blockerOpen - (BLOCKER_MOVE_DEG / SERVO_RANGE_DEG);
        blockerOpen = Math.max(0.0, Math.min(1.0, blockerOpen));
        blockerBlocked = Math.max(0.0, Math.min(1.0, blockerBlocked));

        boolean flywheelOn = false;
        boolean hoodAtPos2 = false;
        boolean blocked = false;   // assumes the blocker starts unblocked
        boolean lastA = false;
        boolean lastX = false;
        boolean lastB = false;

        // Nothing moves during Init. The hood goes to position 1 at Start.
        // The blocker only moves the first time you press B.
        telemetry.addLine("Ready. Press Start.");
        telemetry.update();

        telemetry.addLine("Point the robot AWAY from you before pressing Start (that becomes forward).");
        telemetry.update();

        waitForStart();

        imu.resetYaw();   // the way the robot faces right now becomes "forward"
        boolean lastBack = false;

        hood.setPosition(hoodPos1);

        while (opModeIsActive()) {
            // ---------- Driving (mecanum, field oriented) ----------
            // Back button: make the way the robot faces right now "forward" again
            if (gamepad1.back && !lastBack) {
                imu.resetYaw();
            }
            lastBack = gamepad1.back;

            double stickY = -gamepad1.left_stick_y;    // stick up is negative, so flip it
            double stickX = gamepad1.left_stick_x;
            double turn = gamepad1.right_stick_x;

            // Turn the stick direction by the robot's heading so "up" stays away from you
            double botHeading = imu.getRobotYawPitchRollAngles().getYaw(AngleUnit.RADIANS);
            double strafe = stickX * Math.cos(-botHeading) - stickY * Math.sin(-botHeading);
            double forward = stickX * Math.sin(-botHeading) + stickY * Math.cos(-botHeading);
            strafe *= 1.1;   // strafing is a little weaker than driving forward

            double denominator = Math.max(Math.abs(forward) + Math.abs(strafe) + Math.abs(turn), 1.0);
            frontLeft.setPower((forward + strafe + turn) / denominator);
            backLeft.setPower((forward - strafe + turn) / denominator);
            frontRight.setPower((forward - strafe - turn) / denominator);
            backRight.setPower((forward + strafe - turn) / denominator);

            // ---------- Flywheel: A toggles on/off ----------
            if (gamepad1.a && !lastA) {
                flywheelOn = !flywheelOn;
            }
            lastA = gamepad1.a;
            shooter.setPower(flywheelOn ? SHOOTER_POWER : 0);

            // ---------- Intake: hold triggers (RT in, LT out) ----------
            boolean intakeIn = gamepad1.right_trigger > TRIGGER_THRESHOLD;
            boolean intakeOut = gamepad1.left_trigger > TRIGGER_THRESHOLD;
            if (intakeIn) {
                intake.setPower(INTAKE_POWER);
            } else if (intakeOut) {
                intake.setPower(-INTAKE_POWER);
            } else {
                intake.setPower(0);
            }

            // ---------- Hood: X switches between the two positions ----------
            if (gamepad1.x && !lastX) {
                hoodAtPos2 = !hoodAtPos2;
                hood.setPosition(hoodAtPos2 ? hoodPos2 : hoodPos1);
            }
            lastX = gamepad1.x;

            // ---------- Turret: hold D-pad left / right, very slow ----------
            double turretPower = 0;
            if (gamepad1.dpad_left) {
                turretPower = -TURRET_POWER;
            } else if (gamepad1.dpad_right) {
                turretPower = TURRET_POWER;
            }
            turret1.setPower(turretPower);
            turret2.setPower(turretPower);

            // ---------- Blocker: B toggles block / unblock ----------
            if (gamepad1.b && !lastB) {
                blocked = !blocked;
                blocker.setPosition(blocked ? blockerBlocked : blockerOpen);
            }
            lastB = gamepad1.b;

            // ---------- Telemetry ----------
            telemetry.addData("Heading (deg)", "%.0f", Math.toDegrees(botHeading));
            telemetry.addData("Flywheel", flywheelOn ? "ON" : "off");
            telemetry.addData("Intake", intakeIn ? "in" : (intakeOut ? "out" : "off"));
            telemetry.addData("Hood", hoodAtPos2 ? "position 2" : "position 1");
            telemetry.addData("Turret", turretPower == 0 ? "stopped" : (turretPower < 0 ? "left" : "right"));
            telemetry.addData("Blocker", blocked ? "BLOCKED" : "unblocked");
            telemetry.update();
        }
    }
}
