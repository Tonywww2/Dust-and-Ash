// The direction in which the outside is seen through a place. On a screen there are no directions: there it is flat, and what this
// gives is a place on it. Of all directions only these have no depth at all
vec3 outsideDirection(vec3 toPlace, vec4 place, mat4 projection) {
    return projection[3][3] == 1.0 ? vec3(place.x * projection[1][1] / projection[0][0], place.y, 0.0) : toPlace;
}
