"""Draws the UML, ER and architecture diagrams used in the report (docs/images/*.png).

Run:  python draw_diagrams.py   (requires matplotlib)
All geometry is in inches; the y axis points down.
"""
import math
import os

import matplotlib

matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.patches import Circle, Ellipse, FancyBboxPatch, Polygon, Rectangle

NAVY = "#12263A"
CREAM = "#F6F4EE"
TEAL = "#2B7A9B"
ORANGE = "#E07A2F"
HEAD = "#DCE9EF"
IFACE = "#FBE3D2"
ENUM = "#E6EAEE"
FONT = "Arial"
LH = 0.19  # line height for 8 pt text
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "images")


class Box:
    def __init__(self, x, y, w, h):
        self.x, self.y, self.w, self.h = x, y, w, h

    def top(self, dx=0.0):
        return (self.x + self.w / 2 + dx, self.y)

    def bottom(self, dx=0.0):
        return (self.x + self.w / 2 + dx, self.y + self.h)

    def left(self, dy=None):
        return (self.x, self.y + (self.h / 2 if dy is None else dy))

    def right(self, dy=None):
        return (self.x + self.w, self.y + (self.h / 2 if dy is None else dy))


def canvas(w, h):
    fig = plt.figure(figsize=(w, h))
    ax = fig.add_axes([0, 0, 1, 1])
    ax.set_xlim(0, w)
    ax.set_ylim(h, 0)
    ax.axis("off")
    return fig, ax


def save(fig, name):
    os.makedirs(OUT, exist_ok=True)
    fig.savefig(os.path.join(OUT, name + ".png"), dpi=220, facecolor="white")
    plt.close(fig)


def text(ax, x, y, s, size=8, weight="normal", style="normal", ha="left", va="center", color=NAVY):
    ax.text(x, y, s, fontsize=size, fontweight=weight, fontstyle=style, ha=ha, va=va, color=color, family=FONT)


def cls(ax, x, y, w, name, stereo=None, attrs=(), methods=(), head=HEAD, abstract=False, lh=LH, size=8):
    header = lh * (2 if stereo else 1) + 0.1
    a_h = lh * len(attrs) + 0.1 if attrs else 0.12
    m_h = lh * len(methods) + 0.1 if methods else 0.12
    h = header + a_h + m_h
    ax.add_patch(Rectangle((x, y), w, h, facecolor=CREAM, edgecolor=NAVY, lw=1.0))
    ax.add_patch(Rectangle((x, y), w, header, facecolor=head, edgecolor=NAVY, lw=1.0))
    cy = y + 0.05 + lh / 2
    if stereo:
        text(ax, x + w / 2, cy, stereo, size=size - 1, ha="center", style="italic")
        cy += lh
    text(ax, x + w / 2, cy, name, size=size + 0.5, weight="bold", ha="center", style="italic" if abstract else "normal")
    ax.plot([x, x + w], [y + header + a_h] * 2, color=NAVY, lw=0.8)
    cy = y + header + 0.05 + lh / 2
    for a in attrs:
        text(ax, x + 0.07, cy, a, size=size - 1)
        cy += lh
    cy = y + header + a_h + 0.05 + lh / 2
    for m in methods:
        text(ax, x + 0.07, cy, m, size=size - 1)
        cy += lh
    return Box(x, y, w, h)


def polyline(ax, pts, dashed=False, color=NAVY, lw=1.0):
    ax.plot([p[0] for p in pts], [p[1] for p in pts], color=color, lw=lw, ls=(0, (4, 3)) if dashed else "-",
            solid_capstyle="butt")


def _unit(a, b):
    dx, dy = b[0] - a[0], b[1] - a[1]
    d = math.hypot(dx, dy) or 1
    return dx / d, dy / d


def head_triangle(ax, tip, frm, size=0.15):
    ux, uy = _unit(frm, tip)
    bx, by = tip[0] - ux * size, tip[1] - uy * size
    px, py = -uy * size * 0.6, ux * size * 0.6
    ax.add_patch(Polygon([tip, (bx + px, by + py), (bx - px, by - py)], closed=True, facecolor="white",
                         edgecolor=NAVY, lw=1.0, zorder=5))


def head_open(ax, tip, frm, size=0.13):
    ux, uy = _unit(frm, tip)
    bx, by = tip[0] - ux * size, tip[1] - uy * size
    px, py = -uy * size * 0.5, ux * size * 0.5
    polyline(ax, [(bx + px, by + py), tip, (bx - px, by - py)])


def head_diamond(ax, at, toward, size=0.18):
    ux, uy = _unit(at, toward)
    mx, my = at[0] + ux * size / 2, at[1] + uy * size / 2
    px, py = -uy * size * 0.3, ux * size * 0.3
    ax.add_patch(Polygon([at, (mx + px, my + py), (at[0] + ux * size, at[1] + uy * size), (mx - px, my - py)],
                         closed=True, facecolor="white", edgecolor=NAVY, lw=1.0, zorder=5))


def connect(ax, pts, kind, label=None, lpos=None, lsize=7):
    """kind: inherit, realize, assoc, dep, line"""
    dashed = kind in ("realize", "dep")
    if kind in ("inherit", "realize"):
        ux, uy = _unit(pts[-2], pts[-1])
        end = (pts[-1][0] - ux * 0.15, pts[-1][1] - uy * 0.15)
        polyline(ax, pts[:-1] + [end], dashed)
        head_triangle(ax, pts[-1], pts[-2])
    else:
        polyline(ax, pts, dashed)
        if kind in ("assoc", "dep"):
            head_open(ax, pts[-1], pts[-2])
    if label:
        x, y = lpos if lpos else ((pts[0][0] + pts[-1][0]) / 2, (pts[0][1] + pts[-1][1]) / 2 - 0.1)
        text(ax, x, y, label, size=lsize, ha="center", style="italic")


def bus(ax, children_tops, parent_bottom, y_bus, dashed=False):
    """Inheritance 'tree': several children join one horizontal line, one triangle at the parent."""
    xs = [p[0] for p in children_tops] + [parent_bottom[0]]
    for p in children_tops:
        polyline(ax, [p, (p[0], y_bus)], dashed)
    polyline(ax, [(min(xs), y_bus), (max(xs), y_bus)], dashed)
    connect(ax, [(parent_bottom[0], y_bus), parent_bottom], "realize" if dashed else "inherit")


# ---------------------------------------------------------------------------------------------
def vehicle_hierarchy():
    fig, ax = canvas(10.8, 8.5)
    maint = cls(ax, 0.3, 0.5, 2.75, "Maintainable", "«interface»", (),
                ("+getServiceIntervalKm() : int", "+getKmSinceLastService() : int", "+isServiceDue() : boolean",
                 "+getKmUntilService() : int"), head=IFACE)
    veh = cls(ax, 3.5, 0.5, 3.3, "Vehicle", "«abstract»",
              ("-id : int", "-plateNumber : String", "-brand : String", "-model : String", "-productionYear : int",
               "-dailyRate : double", "-mileage : int", "-lastServiceMileage : int", "-status : VehicleStatus"),
              ("+getType() : VehicleType  {abstract}", "+getDepositAmount() : double  {abstract}",
               "+getInsuranceRatePerDay() : double  {abstract}", "+getMinimumDriverAge() : int  {abstract}",
               "+getSpecificationSummary() : String  {abstract}", "+calculateRentalPrice(days : long) : double",
               "+registerMileage(km : int)", "+markServiced()", "+isAvailable() : boolean"), abstract=True)
    ps = cls(ax, 7.3, 0.5, 3.0, "PricingStrategy", "«interface»", (),
             ("+calculateTotal(base : double, days : long) : double", "+getName() : String"), head=IFACE)
    s1 = cls(ax, 7.3, 2.25, 0.95, "StandardRate", size=7)
    s2 = cls(ax, 8.33, 2.25, 0.95, "WeeklyRate", size=7)
    s3 = cls(ax, 9.36, 2.25, 0.95, "LongTermRate", size=7)
    psv = cls(ax, 7.3, 3.4, 3.0, "PricingService", None, (),
              ("+strategyFor(days : long) : PricingStrategy", "+quote(v, start, end, insurance) : PriceQuote",
               "+lateFee(rental, returnDate) : double", "+extraKilometres(...) : int"))
    car = cls(ax, 0.3, 5.3, 2.5, "Car", None, ("-seats : int", "-transmission : Transmission"),
              ("+calculateRentalPrice(days) : double",))
    van = cls(ax, 3.1, 5.3, 2.4, "Van", None, ("-cargoVolumeM3 : double", "-maxLoadKg : int"),
              ("+isLarge() : boolean", "+calculateRentalPrice(days) : double"))
    moto = cls(ax, 5.8, 5.3, 2.1, "Motorcycle", None, ("-engineCc : int",), ("+getMinimumDriverAge() : int",))
    ev = cls(ax, 0.3, 7.05, 2.5, "ElectricCar", None, ("-batteryCapacityKwh : double", "-rangeKm : int"),
             ("+calculateRentalPrice(days) : double",))
    ch = cls(ax, 3.3, 6.95, 3.35, "Chargeable", "«interface»", ("+REQUIRED_RETURN_LEVEL = 80",),
             ("+getBatteryCapacityKwh() : double", "+getRangeKm() : int",
              "+calculateChargingCost(percent : int) : double"), head=IFACE)
    cls(ax, 8.3, 5.3, 2.0, "VehicleStatus", "«enum»", ("AVAILABLE", "RENTED", "MAINTENANCE", "RETIRED"), head=ENUM)
    cls(ax, 8.3, 6.95, 2.0, "VehicleType", "«enum»", ("CAR, ELECTRIC_CAR,", "VAN, MOTORCYCLE"),
        ("+newInstance() : Vehicle",), head=ENUM)

    bus(ax, [car.top(), van.top(), moto.top()], veh.bottom(), 5.05)
    connect(ax, [ev.top(), car.bottom()], "inherit")
    connect(ax, [ev.right(0.45), (ch.x, ev.y + 0.45)], "realize")
    connect(ax, [veh.left(0.8), maint.right(0.8)], "realize")
    bus(ax, [s1.top(), s2.top(), s3.top()], ps.bottom(), 2.05, dashed=True)
    connect(ax, [psv.right(0.4), (10.55, psv.y + 0.4), (10.55, ps.y + 0.4), ps.right(0.4)], "dep", "selects",
            (10.62, 2.6))
    connect(ax, [psv.left(0.6), (veh.x + veh.w, psv.y + 0.6)], "dep", "asks price", (7.05, psv.y + 0.45))
    save(fig, "class_vehicles")


def domain_model():
    fig, ax = canvas(10.8, 8.3)
    cust = cls(ax, 0.3, 0.5, 2.9, "Customer", None,
               ("-id : int", "-firstName, lastName : String", "-email, phone : String", "-dateOfBirth : LocalDate",
                "-licenseNumber : String", "-licenseExpiry : LocalDate"),
               ("+getAgeOn(date) : int", "+isLicenseValidOn(date) : boolean"))
    rent = cls(ax, 3.85, 0.5, 3.05, "Rental", None,
               ("-id : int", "-customerId, vehicleId : int", "-startDate, plannedEndDate : LocalDate",
                "-actualReturnDate : LocalDate", "-startMileage : int", "-endMileage : Integer",
                "-dailyRate, deposit : double", "-plannedPrice, extraCharges : double", "-finalPrice : Double",
                "-status : RentalStatus"),
               ("+changeStatus(next : RentalStatus)", "+complete(date, mileage, extras)",
                "+isOverdue(today) : boolean", "+getLateDays(returnDate) : long"))
    user = cls(ax, 7.6, 0.5, 3.0, "User", "«abstract»",
               ("-id : int", "-username : String", "-fullName : String", "-passwordHash : String",
                "-passwordSalt : String", "-active : boolean"),
               ("+forRole(role) : User  {static}", "+getRole() : Role  {abstract}",
                "+canManageFleet() : boolean  {abstract}", "+canManageCustomers() : boolean  {abstract}",
                "+canManageRentals() : boolean  {abstract}", "+canManageMaintenance() : boolean  {abstract}",
                "+canManageDamages() : boolean  {abstract}", "+canViewReports() : boolean  {abstract}",
                "+canManageUsers() : boolean", "+canViewOwnRentals() : boolean",
                "+describeAccess() : String  {abstract}"), abstract=True)
    a = cls(ax, 7.56, 5.3, 0.8, "Administrator", size=6)
    r = cls(ax, 8.41, 5.3, 0.6, "Manager", size=6)
    k = cls(ax, 9.06, 5.3, 0.63, "Mechanic", size=6)
    m = cls(ax, 9.74, 5.3, 0.9, "CustomerAccount", None, ("-customerId : int",), size=6)
    bus(ax, [a.top(), r.top(), k.top(), m.top()], user.bottom(), 5.12)
    status = cls(ax, 4.45, 4.65, 2.1, "RentalStatus", "«enum»", ("RESERVED", "ACTIVE", "COMPLETED", "CANCELLED"),
                 ("+canTransitionTo(next) : boolean",), head=ENUM)
    veh = cls(ax, 0.3, 4.65, 2.0, "Vehicle", "«abstract»", abstract=True)
    mr = cls(ax, 0.3, 6.2, 3.7, "MaintenanceRecord", None,
             ("-type : MaintenanceType", "-description : String",
              "-scheduledDate, startedDate, completedDate", "-cost : double"),
             ("+start(date)", "+complete(date, cost, mileage)", "+isInProgress() : boolean"))
    dr = cls(ax, 7.2, 6.2, 3.4, "DamageReport", None,
             ("-reportedDate : LocalDate", "-description : String", "-severity : DamageSeverity",
              "-repairCost : double", "-chargedToCustomer : boolean", "-repaired : boolean"),
             ("+getChargeableAmount() : double",))

    def mult(x, y, s):
        text(ax, x, y, s, 7, ha="center")

    connect(ax, [rent.left(0.8), cust.right(0.8)], "assoc")
    mult(3.7, 1.18, "0..*"), mult(3.32, 1.18, "1")
    connect(ax, [rent.right(0.8), user.left(0.8)], "assoc", "created by", (7.25, 1.15))
    mult(7.05, 1.45, "0..*"), mult(7.47, 1.45, "1")
    connect(ax, [rent.bottom(-1.3), (rent.x + 0.22, 5.05), veh.right(0.4)], "assoc")
    mult(4.3, rent.y + rent.h + 0.12, "0..*"), mult(2.45, 4.95, "1")
    connect(ax, [rent.bottom(0.1), (rent.x + rent.w / 2 + 0.1, status.y)], "assoc")
    connect(ax, [mr.top(-0.85), (mr.x + mr.w / 2 - 0.85, veh.y + veh.h)], "assoc")
    mult(1.6, 6.08, "0..*"), mult(1.6, 5.45, "1")
    connect(ax, [mr.bottom(1.0), (mr.x + mr.w / 2 + 1.0, 8.17), (10.72, 8.17), (10.72, 3.7), (user.x + user.w, 3.7)],
            "assoc", "mechanic", (5.9, 8.05))
    mult(10.68, 3.55, "0..1"), mult(3.0, mr.y + mr.h + 0.1, "0..*")
    connect(ax, [dr.left(1.4), (4.4, dr.y + 1.4), (4.4, 5.35), (veh.x + veh.w, 5.35)], "assoc")
    mult(6.95, dr.y + 1.27, "0..*"), mult(2.45, 5.5, "1")
    connect(ax, [dr.top(-1.45), (dr.x + dr.w / 2 - 1.45, 3.0), (rent.x + rent.w, 3.0)], "assoc")
    mult(7.55, 6.08, "0..*"), mult(7.08, 2.86, "0..1")
    save(fig, "class_domain")


def layers_dip():
    fig, ax = canvas(10.8, 8.9)
    rs = cls(ax, 0.3, 0.5, 3.0, "RentalService", None, (),
             ("+createRental(...) : Rental", "+pickUp(id) : Rental", "+returnVehicle(...) : ReturnSummary",
              "+cancel(id) : Rental"))
    ep = cls(ax, 4.0, 0.5, 2.8, "EventPublisher", None, (),
             ("+subscribe(l : RentalEventListener)", "+rentalCreated(r)", "+vehicleReturned(r, summary)",
              "+serviceDue(v)"))
    rel = cls(ax, 7.5, 0.5, 3.0, "RentalEventListener", "«interface»", (),
              ("+onRentalCreated(r)  {default}", "+onVehicleReturned(r, s)  {default}", "+onServiceDue(v)  {default}"),
              head=IFACE)
    l1 = cls(ax, 7.5, 2.45, 1.45, "LoggingEventListener", size=7)
    l2 = cls(ax, 9.05, 2.45, 1.45, "MainWindow listener", size=7)
    repo = cls(ax, 3.0, 2.55, 3.3, "Repository<T>", "«interface»", (),
               ("+findById(id) : Optional<T>", "+findAll() : List<T>", "+save(entity : T) : T", "+deleteById(id)",
                "+count() : long"), head=IFACE)
    vr = cls(ax, 0.3, 4.75, 2.2, "VehicleRepository", "«interface»", (), ("+search(text, type, status)",), head=IFACE)
    rr = cls(ax, 2.7, 4.75, 2.2, "RentalRepository", "«interface»", (), ("+existsOverlapping(...)",), head=IFACE)
    cr = cls(ax, 5.1, 4.75, 2.2, "CustomerRepository", "«interface»", (), ("+existsByEmail(...)",), head=IFACE)
    jv = cls(ax, 0.3, 6.35, 2.2, "JdbcVehicleRepository", size=7)
    jr = cls(ax, 2.7, 6.35, 2.2, "JdbcRentalRepository", size=7)
    jc = cls(ax, 5.1, 6.35, 2.2, "JdbcCustomerRepository", size=7)
    sup = cls(ax, 7.75, 4.75, 2.85, "JdbcRepositorySupport", "«abstract»", (),
              ("#queryList(sql, mapper, params)", "#executeUpdate(sql, params)", "#executeInsert(sql, params) : int"),
              abstract=True)
    cf = cls(ax, 7.75, 6.6, 2.85, "ConnectionFactory", "«interface»", (),
             ("+getConnection() : Connection", "+inTransaction(work) : T"), head=IFACE)
    sq = cls(ax, 7.75, 8.15, 2.85, "SqliteConnectionFactory", size=7)

    bus(ax, [vr.top(), rr.top(), cr.top()], repo.bottom(), 4.5)
    for impl, itf in ((jv, vr), (jr, rr), (jc, cr)):
        connect(ax, [impl.top(), itf.bottom()], "realize")
    for impl in (jv, jr, jc):
        polyline(ax, [impl.bottom(), (impl.bottom()[0], 7.25)])
    polyline(ax, [(jv.bottom()[0], 7.25), (7.5, 7.25)])
    connect(ax, [(7.5, 7.25), (7.5, sup.y + 0.6), sup.left(0.6)], "inherit")
    connect(ax, [sup.bottom(), cf.top()], "assoc")
    connect(ax, [sq.top(), cf.bottom()], "realize")
    connect(ax, [rs.bottom(-0.9), (rs.x + rs.w / 2 - 0.9, vr.y)], "assoc", "uses Vehicle-, Rental-,\nCustomerRepository",
            (1.55, 3.4))
    connect(ax, [rs.right(0.45), ep.left(0.45)], "assoc")
    head_diamond(ax, ep.right(0.45), rel.left(0.45))
    connect(ax, [(ep.x + ep.w + 0.18, ep.y + 0.45), rel.left(0.45)], "assoc", "*", (7.35, 0.82))
    bus(ax, [l1.top(), l2.top()], rel.bottom(), 2.25, dashed=True)
    connect(ax, [rs.right(1.0), (3.6, rs.y + 1.0), (3.6, 2.2), (7.45, 2.2), (7.45, 4.3), (10.7, 4.3),
                 (10.7, cf.y + 0.55), cf.right(0.55)], "dep")
    text(ax, 9.3, 4.18, "inTransaction(...)", 7, style="italic")
    save(fig, "class_layers")


# ---------------------------------------------------------------------------------------------
def entity(ax, x, y, w, name, cols, lh=0.168):
    header = 0.3
    h = header + lh * len(cols) + 0.1
    ax.add_patch(Rectangle((x, y), w, h, facecolor=CREAM, edgecolor=NAVY, lw=1.0))
    ax.add_patch(Rectangle((x, y), w, header, facecolor=HEAD, edgecolor=NAVY, lw=1.0))
    text(ax, x + w / 2, y + header / 2, name, 8.5, "bold", ha="center")
    cy = y + header + 0.05 + lh / 2
    for c in cols:
        key = "PK" in c or "FK" in c
        text(ax, x + 0.07, cy, c, 7, weight="bold" if "PK" in c else "normal", color=TEAL if key else NAVY)
        cy += lh
    return Box(x, y, w, h)


def er_end(ax, end, prev, kind):
    ux, uy = _unit(end, prev)
    px, py = -uy, ux

    def tick(d, half=0.08):
        cx, cy = end[0] + ux * d, end[1] + uy * d
        polyline(ax, [(cx + px * half, cy + py * half), (cx - px * half, cy - py * half)])

    def circ(d):
        ax.add_patch(Circle((end[0] + ux * d, end[1] + uy * d), 0.045, facecolor="white", edgecolor=NAVY, lw=1,
                            zorder=5))

    if kind in ("many", "zero_many"):
        bx, by = end[0] + ux * 0.17, end[1] + uy * 0.17
        for s in (-1, 0, 1):
            polyline(ax, [(bx, by), (end[0] + px * 0.09 * s, end[1] + py * 0.09 * s)])
        if kind == "zero_many":
            circ(0.25)
    if kind == "one":
        tick(0.07), tick(0.14)
    if kind == "zero_one":
        tick(0.08), circ(0.2)


def relation(ax, pts, a_kind, b_kind):
    polyline(ax, pts)
    er_end(ax, pts[0], pts[1], a_kind)
    er_end(ax, pts[-1], pts[-2], b_kind)


def er_diagram():
    fig, ax = canvas(10.8, 7.3)
    users = entity(ax, 0.3, 0.5, 2.35, "users",
                   ("id : INTEGER  PK", "username : TEXT  UNIQUE", "password_hash : TEXT", "password_salt : TEXT",
                    "full_name : TEXT", "role : TEXT  CHECK", "active : INTEGER  CHECK",
                    "customer_id : INTEGER  FK UNIQUE NULL"))
    cust = entity(ax, 0.3, 2.75, 2.35, "customers",
                  ("id : INTEGER  PK", "first_name : TEXT", "last_name : TEXT", "email : TEXT  UNIQUE",
                   "phone : TEXT", "date_of_birth : TEXT", "license_number : TEXT  UNIQUE", "license_expiry : TEXT"))
    rent = entity(ax, 3.2, 0.5, 2.6, "rentals",
                  ("id : INTEGER  PK", "customer_id : INTEGER  FK", "vehicle_id : INTEGER  FK",
                   "created_by : INTEGER  FK", "start_date : TEXT", "planned_end_date : TEXT",
                   "actual_return_date : TEXT  NULL", "start_mileage : INTEGER", "end_mileage : INTEGER  NULL",
                   "daily_rate : REAL  CHECK > 0", "with_insurance : INTEGER", "deposit : REAL",
                   "planned_price : REAL", "extra_charges : REAL", "final_price : REAL  NULL",
                   "status : TEXT  CHECK"))
    veh = entity(ax, 6.4, 0.5, 2.25, "vehicles",
                 ("id : INTEGER  PK", "vehicle_type : TEXT  CHECK", "plate_number : TEXT  UNIQUE", "brand : TEXT",
                  "model : TEXT", "production_year : INTEGER", "daily_rate : REAL  CHECK > 0", "mileage : INTEGER",
                  "last_service_mileage : INTEGER", "status : TEXT  CHECK"))
    car = entity(ax, 9.1, 0.5, 1.65, "car_details", ("vehicle_id  PK, FK", "seats : INTEGER", "transmission : TEXT"))
    ev = entity(ax, 9.1, 1.75, 1.65, "electric_car_details",
                ("vehicle_id  PK, FK", "battery_capacity_kwh", "range_km : INTEGER"))
    van = entity(ax, 9.1, 3.0, 1.65, "van_details", ("vehicle_id  PK, FK", "cargo_volume_m3 : REAL",
                                                      "max_load_kg : INTEGER"))
    moto = entity(ax, 9.1, 4.25, 1.65, "motorcycle_details", ("vehicle_id  PK, FK", "engine_cc : INTEGER"))
    mr = entity(ax, 3.2, 4.55, 2.6, "maintenance_records",
                ("id : INTEGER  PK", "vehicle_id : INTEGER  FK", "mechanic_id : INTEGER  FK NULL",
                 "maintenance_type : TEXT  CHECK", "description : TEXT", "scheduled_date : TEXT",
                 "started_date : TEXT  NULL", "completed_date : TEXT  NULL", "cost : REAL  CHECK >= 0",
                 "mileage_at_service : INTEGER"))
    dmg = entity(ax, 6.4, 3.35, 1.75, "damage_reports",
                 ("id : INTEGER  PK", "vehicle_id : INTEGER  FK", "rental_id : INTEGER  FK NULL",
                  "reported_date : TEXT", "description : TEXT", "severity : TEXT  CHECK", "repair_cost : REAL",
                  "charged_to_customer", "repaired : INTEGER"))

    relation(ax, [users.right(0.65), rent.left(0.65)], "one", "zero_many")
    relation(ax, [cust.top(0.6), (cust.x + cust.w / 2 + 0.6, users.y + users.h)], "one", "zero_one")
    relation(ax, [cust.right(0.3), (rent.x, cust.y + 0.3)], "one", "zero_many")
    relation(ax, [veh.left(0.8), rent.right(0.8)], "one", "zero_many")
    relation(ax, [users.left(1.2), (0.15, users.y + 1.2), (0.15, 6.0), (mr.x, 6.0)], "zero_one", "zero_many")
    relation(ax, [veh.bottom(0.75), (veh.x + veh.w / 2 + 0.75, 5.75), (mr.x + mr.w, 5.75)], "one", "zero_many")
    relation(ax, [veh.bottom(-0.4), (veh.x + veh.w / 2 - 0.4, dmg.y)], "one", "zero_many")
    relation(ax, [rent.bottom(0.9), (rent.x + rent.w / 2 + 0.9, 3.85), (5.95, 3.85), (5.95, dmg.y + 0.5),
                  dmg.left(0.5)], "zero_one", "zero_many")
    relation(ax, [veh.right(0.5), car.left(0.5)], "one", "zero_one")
    relation(ax, [car.bottom(), ev.top()], "one", "zero_one")
    relation(ax, [veh.right(1.3), (8.85, veh.y + 1.3), (8.85, van.y + 0.5), van.left(0.5)], "one", "zero_one")
    relation(ax, [veh.bottom(0.975), (veh.x + veh.w / 2 + 0.975, moto.y + 0.45), moto.left(0.45)], "one", "zero_one")
    save(fig, "er_diagram")


# ---------------------------------------------------------------------------------------------
def actor(ax, x, y, name):
    ax.add_patch(Circle((x, y), 0.12, facecolor=HEAD, edgecolor=NAVY, lw=1.2))
    polyline(ax, [(x, y + 0.12), (x, y + 0.5)], lw=1.2)
    polyline(ax, [(x - 0.22, y + 0.25), (x + 0.22, y + 0.25)], lw=1.2)
    polyline(ax, [(x - 0.18, y + 0.78), (x, y + 0.5), (x + 0.18, y + 0.78)], lw=1.2)
    text(ax, x, y + 0.95, name, 8, "bold", ha="center")
    return (x, y + 0.35)


def use_cases():
    fig, ax = canvas(7.6, 7.45)
    ax.add_patch(Rectangle((1.9, 0.25), 3.85, 6.45, facecolor="white", edgecolor=TEAL, lw=1.2))
    text(ax, 3.82, 0.42, "Car Rental Management System", 8.5, "bold", ha="center", color=TEAL)
    names = ["Log in / log out", "Browse and search fleet", "View own profile and rentals",
             "Manage customers (CRUD)", "Create rental / reservation", "Pick up reserved vehicle",
             "Return vehicle (final price)", "Cancel rental", "View and export reports", "Report / repair damage",
             "Schedule and complete\nmaintenance", "Manage vehicles and prices", "Manage users (generated logins)"]
    centers = []
    for i, n in enumerate(names):
        cy = 0.85 + i * 0.47
        ax.add_patch(Ellipse((3.82, cy), 3.0, 0.4, facecolor=CREAM, edgecolor=NAVY, lw=1.0))
        text(ax, 3.82, cy, n, 7.5, ha="center")
        centers.append(cy)
    manager = actor(ax, 0.7, 2.6, "Manager")
    admin = actor(ax, 0.7, 5.55, "Administrator")
    customer = actor(ax, 6.85, 1.1, "Customer")
    mechanic = actor(ax, 6.85, 4.6, "Mechanic")
    for i in [0, 1] + list(range(3, 10)) + [11]:
        polyline(ax, [(manager[0] + 0.25, manager[1]), (2.33, centers[i])], color=TEAL, lw=0.7)
    for i in (0, 1, 9, 10):
        polyline(ax, [(mechanic[0] - 0.25, mechanic[1]), (5.31, centers[i])], color=NAVY, lw=0.7, dashed=False)
    polyline(ax, [(admin[0] + 0.25, admin[1]), (2.33, centers[10])], color=NAVY, lw=0.7)
    polyline(ax, [(admin[0] + 0.25, admin[1]), (2.33, centers[12])], color=NAVY, lw=0.7)
    for i in (0, 1, 2):
        polyline(ax, [(customer[0] - 0.25, customer[1]), (5.31, centers[i])], color=ORANGE, lw=0.7)
    # actor generalisation: the administrator can do everything a manager can, plus user management
    connect(ax, [(0.7, 5.4), (0.7, 3.75)], "inherit")
    text(ax, 3.82, 7.0, "Administrator inherits all manager use cases and also does maintenance; the customer only sees own data", 7,
         style="italic", ha="center")
    save(fig, "use_cases")


def component(ax, x, y, w, h, label, fill=CREAM):
    ax.add_patch(FancyBboxPatch((x, y), w, h, boxstyle="round,pad=0,rounding_size=0.06", facecolor=fill,
                                edgecolor=NAVY, lw=1.0))
    text(ax, x + w / 2, y + h / 2, label, 7.5, ha="center")
    return Box(x, y, w, h)


def band(ax, x, y, w, h, title, color):
    ax.add_patch(Rectangle((x, y), w, h, facecolor="white", edgecolor=color, lw=1.4))
    ax.add_patch(Rectangle((x, y), w, 0.26, facecolor=color, edgecolor=color, lw=1.4))
    text(ax, x + 0.1, y + 0.13, title, 8, "bold", color="white")


def architecture():
    fig, ax = canvas(7.6, 6.5)
    band(ax, 0.2, 0.2, 5.4, 1.25, "Presentation layer - JavaFX (UI package)", NAVY)
    p1 = component(ax, 0.35, 0.6, 1.55, 0.65, "CarRentalApp\nMainWindow")
    p2 = component(ax, 2.0, 0.6, 1.7, 0.65, "AbstractCrudView\n+ 6 list views\nReportView")
    p3 = component(ax, 3.8, 0.6, 1.65, 0.65, "FormDialog\n+ 9 dialog forms")
    band(ax, 0.2, 1.8, 5.4, 1.55, "Business layer - services", TEAL)
    b1 = component(ax, 0.35, 2.2, 1.6, 0.45, "AuthService\nUserService")
    b2 = component(ax, 2.05, 2.2, 1.65, 0.45, "VehicleService\nCustomerService")
    b3 = component(ax, 3.8, 2.2, 1.65, 0.45, "RentalService\nPricingService")
    b4 = component(ax, 0.35, 2.78, 2.5, 0.45, "MaintenanceService, DamageService\nReportService")
    b5 = component(ax, 2.95, 2.78, 2.5, 0.45, "EventPublisher (Observer)\nRentalEventListener", fill=IFACE)
    band(ax, 0.2, 3.7, 5.4, 1.3, "Data access layer - JDBC (repositories, database)", ORANGE)
    d1 = component(ax, 0.35, 4.1, 1.6, 0.7, "Repository<T>\n+ 7 interfaces", fill=IFACE)
    d2 = component(ax, 2.05, 4.1, 1.65, 0.7, "Jdbc*Repository\nJdbcRepository-\nSupport")
    d3 = component(ax, 3.8, 4.1, 1.65, 0.7, "SqliteConnection-\nFactory\n(transactions)")
    band(ax, 5.85, 0.2, 1.55, 4.8, "Domain model", "#5D6B78")
    for i, s in enumerate(["Vehicle\nCar\nElectricCar\nVan\nMotorcycle", "User\nAdministrator\nManager\nMechanic\nCustomerAccount",
                           "Customer\nRental\nRentalStatus", "Maintenance-\nRecord\nDamageReport",
                           "PricingStrategy\n+ 3 rates"]):
        component(ax, 5.97, 0.55 + i * 0.89, 1.31, 0.8, s)
    # database
    ax.add_patch(Rectangle((2.05, 5.5), 1.65, 0.6, facecolor=HEAD, edgecolor=NAVY, lw=1.0))
    ax.add_patch(Ellipse((2.875, 5.5), 1.65, 0.22, facecolor=HEAD, edgecolor=NAVY, lw=1.0))
    ax.add_patch(Ellipse((2.875, 6.1), 1.65, 0.22, facecolor=HEAD, edgecolor=NAVY, lw=1.0, zorder=0))
    text(ax, 2.875, 5.82, "SQLite\ndata/car_rental.db", 7.5, ha="center")
    for frm, to in ((p2.bottom(), b2.top()), (p3.bottom(), b3.top()), (p1.bottom(), b1.top())):
        connect(ax, [frm, to], "dep")
    for frm, to in ((b1.bottom(), d1.top()), (b4.bottom(), (b4.bottom()[0], d1.y)), (b3.bottom(), (b3.bottom()[0], 2.78))):
        pass
    connect(ax, [b4.bottom(-0.4), (b4.x + b4.w / 2 - 0.4, d1.y)], "dep")
    connect(ax, [d2.left(0.35), d1.right(0.35)], "realize")
    connect(ax, [d2.right(0.35), d3.left(0.35)], "dep")
    connect(ax, [d3.bottom(), (d3.x + d3.w / 2, 5.8), (3.7, 5.8)], "dep", "JDBC", (4.3, 5.68))
    text(ax, 0.2, 6.35, "Arrows show 'depends on'. Every layer uses the domain model; services know only "
                        "repository interfaces.", 7, style="italic")
    save(fig, "architecture")


def state_box(ax, x, y, w, label, fill=CREAM):
    return component(ax, x, y, w, 0.5, label, fill)


def rental_states():
    fig, ax = canvas(7.6, 3.6)
    ax.add_patch(Circle((0.45, 1.75), 0.11, facecolor=NAVY))
    res = state_box(ax, 1.7, 0.45, 1.6, "RESERVED")
    act = state_box(ax, 1.7, 2.55, 1.6, "ACTIVE", HEAD)
    comp = state_box(ax, 4.7, 2.55, 1.6, "COMPLETED")
    canc = state_box(ax, 4.7, 0.45, 1.6, "CANCELLED", IFACE)
    ax.add_patch(Circle((7.05, 1.75), 0.13, facecolor="white", edgecolor=NAVY, lw=1.2))
    ax.add_patch(Circle((7.05, 1.75), 0.07, facecolor=NAVY))
    connect(ax, [(0.55, 1.68), res.left()], "assoc", "start date\nin the future", (0.95, 1.0))
    connect(ax, [(0.55, 1.82), act.left()], "assoc", "start date\n= today", (0.95, 2.55))
    connect(ax, [res.bottom(), act.top()], "assoc", "pick up", (2.85, 1.75))
    connect(ax, [res.right(), canc.left()], "assoc", "cancel", (4.0, 0.58))
    connect(ax, [act.right(-0.12), (canc.x + 0.2, canc.y + canc.h)], "assoc", "cancel\n(vehicle freed)", (3.75, 1.45))
    connect(ax, [act.right(0.12), comp.left(0.12)], "assoc", "return vehicle\n(final price)", (4.0, 3.15))
    connect(ax, [comp.right(), (6.95, 1.86)], "assoc")
    connect(ax, [canc.right(), (6.95, 1.64)], "assoc", "may be deleted", (6.85, 0.95))
    save(fig, "rental_states")


if __name__ == "__main__":
    vehicle_hierarchy()
    domain_model()
    layers_dip()
    er_diagram()
    use_cases()
    architecture()
    rental_states()
    print("Diagrams written to", os.path.abspath(OUT))
