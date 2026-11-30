#!/bin/bash
helpFunction()
{
   echo ""
   echo "Usage: $0 -p port [-n container_name]"
   echo -e "\t-p host port to expose the SSD gen api on (on 127.0.0.1 only)"
   echo -e "\t-n container_name (default: sdd_gen_cont)"
   exit 1 # Exit script after printing help
}

image_name="ssd_gen:latest"  # image name, check build_docker.sh for details
container_name="sdd_gen_cont"  # default container name

while getopts "p:n:" opt
do
   case "$opt" in
      p ) port="$OPTARG" ;;
      n ) container_name="$OPTARG" ;;
      ? ) helpFunction ;; # Print helpFunction in case parameter is non-existent
   esac
done

# Print helpFunction in case parameters are empty
if [ -z "$port" ]
then
   echo "Some or all of the parameters are empty";
   helpFunction
fi

# Remove any existing container with this exact name, whether it is running or stopped
if docker ps -a --format '{{.Names}}' | grep -Fxq "$container_name"; then
    echo "Stopping and removing existing docker container '${container_name}'"
    docker rm -f "$container_name" > /dev/null
fi

# Generated documents are written to /data/workspaces/<username> inside the container (see the Dockerfile).
# Mount generated_data there, so the documents persist on the host. The container runs with the user id and the
# group id of the user of this script, thus the documents belong to this user.
mkdir -p "$PWD/generated_data"

echo "Check http://localhost:$port/api/ws/ to access SSD gen api. Use username and password admin/admin to login"
echo "Generated documents will be saved under $PWD/generated_data/<username>"

# Publish the port on the loopback interface only. Thus, other computers on the network cannot connect to the app.
# In the container, the app listens on all interfaces. Docker can publish the port only in this condition.
# FS_GENERATOR_THREADS goes to the container only if you set it (README, "Speed and memory").
docker run --rm -d \
      --name "$container_name" \
      --user "$(id -u):$(id -g)" \
      -p "127.0.0.1:$port":9080 \
      -v "$PWD/generated_data":/data/workspaces \
      -e FS_GENERATOR_THREADS \
      "$image_name"
